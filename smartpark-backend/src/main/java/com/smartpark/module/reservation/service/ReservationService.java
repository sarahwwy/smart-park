package com.smartpark.module.reservation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpark.common.exception.BizException;
import com.smartpark.module.message.entity.Notification;
import com.smartpark.module.message.mapper.NotificationMapper;
import com.smartpark.module.parking.entity.ParkingLot;
import com.smartpark.module.parking.entity.ParkingSpace;
import com.smartpark.module.parking.mapper.ParkingLotMapper;
import com.smartpark.module.parking.mapper.ParkingSpaceMapper;
import com.smartpark.module.reservation.entity.Reservation;
import com.smartpark.module.reservation.mapper.ReservationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private final ReservationMapper reservationMapper;
    private final ParkingSpaceMapper spaceMapper;
    private final ParkingLotMapper lotMapper;
    private final NotificationMapper notificationMapper;

    @Transactional(rollbackFor = Exception.class)
    public Reservation createReservation(Long userId, Long lotId, Long spaceId, String plateNumber,
                                         Long vehicleId, LocalDateTime arriveTime) {
        if (lotId == null || spaceId == null || !StringUtils.hasText(plateNumber)) {
            throw new BizException("停车场、车位与车牌号不能为空");
        }
        String plate = plateNumber.trim().toUpperCase();

        // 防止同一车牌重复存在进行中的预约
        long activeCount = reservationMapper.selectCount(
                new LambdaQueryWrapper<Reservation>()
                        .eq(Reservation::getPlateNumber, plate)
                        .in(Reservation::getStatus, List.of("PENDING", "CONFIRMED"))
        );
        if (activeCount > 0) {
            throw new BizException("该车辆已有进行中的车位预约，请勿重复预约");
        }

        ParkingSpace space = spaceMapper.selectById(spaceId);
        if (space == null || !space.getLotId().equals(lotId)) {
            throw new BizException(404, "目标车位不存在");
        }
        if (!"FREE".equals(space.getStatus())) {
            throw new BizException("手慢了，该车位已被占用或预约");
        }

        // 依赖 MyBatis-Plus @Version 乐观锁防并发超卖
        space.setStatus("RESERVED");
        int updated = spaceMapper.updateById(space);
        if (updated == 0) {
            throw new BizException("并发冲突：该车位刚刚被他人抢先预约，请重新选择");
        }
        lotMapper.decrementAvailable(lotId);

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime plannedArrive = arriveTime != null ? arriveTime : now.plusMinutes(30);
        LocalDateTime expireTime = plannedArrive.plusMinutes(30);

        Reservation res = new Reservation();
        res.setUserId(userId);
        res.setVehicleId(vehicleId);
        res.setPlateNumber(plate);
        res.setLotId(lotId);
        res.setSpaceId(spaceId);
        res.setReserveTime(now);
        res.setArriveTime(plannedArrive);
        res.setExpireTime(expireTime);
        res.setReminded(0);
        res.setStatus("CONFIRMED");
        reservationMapper.insert(res);

        ParkingLot lot = lotMapper.selectById(lotId);
        pushNotice(userId, "车位预约成功",
                String.format("您已成功预约 %s 车位 %s（车牌 %s），请于过期时间前入场。",
                        lot != null ? lot.getName() : "停车场", space.getSpaceNo(), plate),
                "SYSTEM");
        return res;
    }

    @Transactional(rollbackFor = Exception.class)
    public void cancelReservation(Long userId, Long reservationId, boolean isAdmin) {
        Reservation res = reservationMapper.selectById(reservationId);
        if (res == null) {
            throw new BizException(404, "预约记录不存在");
        }
        if (!isAdmin && !res.getUserId().equals(userId)) {
            throw new BizException(403, "无权操作他人预约");
        }
        if (!"CONFIRMED".equals(res.getStatus()) && !"PENDING".equals(res.getStatus())) {
            throw new BizException("当前状态不可取消预约");
        }
        res.setStatus("CANCELLED");
        reservationMapper.updateById(res);
        releaseSpace(res.getLotId(), res.getSpaceId());
    }

    /**
     * 扫描即将过期（30 分钟内）的预约发送预警通知，并自动释放已超时的预约车位。
     */
    @Transactional(rollbackFor = Exception.class)
    public int[] scanWarningsAndReleaseExpired() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime warnDeadline = now.plusMinutes(30);

        // 1. 提前 30 分钟预警通知
        List<Reservation> toWarn = reservationMapper.selectList(
                new LambdaQueryWrapper<Reservation>()
                        .eq(Reservation::getStatus, "CONFIRMED")
                        .eq(Reservation::getReminded, 0)
                        .gt(Reservation::getExpireTime, now)
                        .le(Reservation::getExpireTime, warnDeadline)
        );
        for (Reservation r : toWarn) {
            r.setReminded(1);
            reservationMapper.updateById(r);
            pushNotice(r.getUserId(), "预约即将过期",
                    String.format("您预约的车位（车牌 %s）将于30分钟内过期，请尽快前往停车场入场。", r.getPlateNumber()),
                    "RESERVE_EXPIRE");
        }

        // 2. 超时自动释放车位
        List<Reservation> expired = reservationMapper.selectList(
                new LambdaQueryWrapper<Reservation>()
                        .in(Reservation::getStatus, List.of("PENDING", "CONFIRMED"))
                        .le(Reservation::getExpireTime, now)
        );
        for (Reservation r : expired) {
            r.setStatus("EXPIRED");
            reservationMapper.updateById(r);
            releaseSpace(r.getLotId(), r.getSpaceId());
            pushNotice(r.getUserId(), "车位预约已过期",
                    String.format("您预约的车位（车牌 %s）已超时未入场，系统已自动释放该车位。", r.getPlateNumber()),
                    "RESERVE_EXPIRE");
        }
        return new int[]{toWarn.size(), expired.size()};
    }

    public List<Reservation> listUserReservations(Long userId, String status) {
        LambdaQueryWrapper<Reservation> qw = new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getUserId, userId);
        if (StringUtils.hasText(status) && !"ALL".equalsIgnoreCase(status)) {
            qw.eq(Reservation::getStatus, status);
        }
        qw.orderByDesc(Reservation::getId);
        return reservationMapper.selectList(qw);
    }

    public List<Reservation> listAllReservations(String status, String plateNumber) {
        LambdaQueryWrapper<Reservation> qw = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) qw.eq(Reservation::getStatus, status);
        if (StringUtils.hasText(plateNumber)) qw.like(Reservation::getPlateNumber, plateNumber.trim().toUpperCase());
        qw.orderByDesc(Reservation::getId);
        return reservationMapper.selectList(qw);
    }

    private void releaseSpace(Long lotId, Long spaceId) {
        if (spaceId != null) {
            ParkingSpace space = spaceMapper.selectById(spaceId);
            if (space != null && "RESERVED".equals(space.getStatus())) {
                space.setStatus("FREE");
                spaceMapper.updateById(space);
                lotMapper.incrementAvailable(lotId);
            }
        }
    }

    private void pushNotice(Long userId, String title, String content, String msgType) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setTitle(title);
        n.setContent(content);
        n.setMsgType(msgType);
        n.setIsRead(0);
        notificationMapper.insert(n);
    }
}
