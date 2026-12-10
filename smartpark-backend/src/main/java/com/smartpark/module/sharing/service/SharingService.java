package com.smartpark.module.sharing.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpark.common.exception.BizException;
import com.smartpark.module.message.entity.Notification;
import com.smartpark.module.message.mapper.NotificationMapper;
import com.smartpark.module.parking.entity.ParkingSpace;
import com.smartpark.module.parking.mapper.ParkingSpaceMapper;
import com.smartpark.module.sharing.entity.SharedSpaceListing;
import com.smartpark.module.sharing.mapper.SharedSpaceListingMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SharingService {

    private final SharedSpaceListingMapper listingMapper;
    private final ParkingSpaceMapper spaceMapper;
    private final NotificationMapper notificationMapper;

    @Transactional(rollbackFor = Exception.class)
    public SharedSpaceListing publish(Long ownerUserId, Long lotId, Long spaceId,
                                      LocalDateTime shareStart, LocalDateTime shareEnd, BigDecimal hourlyPrice) {
        if (lotId == null || spaceId == null || hourlyPrice == null) {
            throw new BizException("停车场、车位与共享单价不能为空");
        }
        ParkingSpace space = spaceMapper.selectById(spaceId);
        if (space == null || !space.getLotId().equals(lotId)) {
            throw new BizException(404, "目标车位不存在");
        }
        SharedSpaceListing listing = new SharedSpaceListing();
        listing.setOwnerUserId(ownerUserId);
        listing.setLotId(lotId);
        listing.setSpaceId(spaceId);
        listing.setShareStart(shareStart != null ? shareStart : LocalDateTime.now());
        listing.setShareEnd(shareEnd != null ? shareEnd : LocalDateTime.now().plusHours(8));
        listing.setHourlyPrice(hourlyPrice);
        listing.setOwnerRatio(new BigDecimal("0.70"));
        listing.setAuditStatus("PENDING");
        listing.setStatus("ACTIVE");
        listingMapper.insert(listing);
        return listing;
    }

    public List<SharedSpaceListing> listMine(Long ownerUserId) {
        return listingMapper.selectList(
                new LambdaQueryWrapper<SharedSpaceListing>()
                        .eq(SharedSpaceListing::getOwnerUserId, ownerUserId)
                        .orderByDesc(SharedSpaceListing::getId)
        );
    }

    public List<SharedSpaceListing> listAvailable(Long lotId) {
        LambdaQueryWrapper<SharedSpaceListing> qw = new LambdaQueryWrapper<SharedSpaceListing>()
                .eq(SharedSpaceListing::getAuditStatus, "APPROVED")
                .eq(SharedSpaceListing::getStatus, "ACTIVE");
        if (lotId != null) qw.eq(SharedSpaceListing::getLotId, lotId);
        qw.orderByDesc(SharedSpaceListing::getId);
        return listingMapper.selectList(qw);
    }

    public List<SharedSpaceListing> adminList(String auditStatus) {
        LambdaQueryWrapper<SharedSpaceListing> qw = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(auditStatus)) qw.eq(SharedSpaceListing::getAuditStatus, auditStatus);
        qw.orderByDesc(SharedSpaceListing::getId);
        return listingMapper.selectList(qw);
    }

    @Transactional(rollbackFor = Exception.class)
    public SharedSpaceListing audit(Long id, boolean approved) {
        SharedSpaceListing listing = listingMapper.selectById(id);
        if (listing == null) {
            throw new BizException(404, "共享发布记录不存在");
        }
        listing.setAuditStatus(approved ? "APPROVED" : "REJECTED");
        listingMapper.updateById(listing);

        if (approved) {
            ParkingSpace space = spaceMapper.selectById(listing.getSpaceId());
            if (space != null) {
                space.setIsShared(1);
                space.setOwnerUserId(listing.getOwnerUserId());
                spaceMapper.updateById(space);
            }
        }

        Notification n = new Notification();
        n.setUserId(listing.getOwnerUserId());
        n.setTitle(approved ? "共享车位审核通过" : "共享车位审核未通过");
        n.setContent(approved ? "您发布的闲置共享车位已通过审核并上架，订单完成后将自动分成至您的钱包。"
                : "您发布的闲置共享车位未通过审核，请核对车位信息后重新提交。");
        n.setMsgType("SYSTEM");
        n.setIsRead(0);
        notificationMapper.insert(n);
        return listing;
    }
}
