package com.smartpark.module.gate.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpark.common.exception.BizException;
import com.smartpark.module.auth.entity.Vehicle;
import com.smartpark.module.auth.mapper.VehicleMapper;
import com.smartpark.module.billing.ParkingFeeCalculator;
import com.smartpark.module.billing.entity.ParkingOrder;
import com.smartpark.module.billing.entity.Payment;
import com.smartpark.module.billing.mapper.ParkingOrderMapper;
import com.smartpark.module.billing.mapper.PaymentMapper;
import com.smartpark.module.gate.entity.ParkingRecord;
import com.smartpark.module.gate.entity.PlateAuditRecord;
import com.smartpark.module.gate.mapper.ParkingRecordMapper;
import com.smartpark.module.gate.mapper.PlateAuditRecordMapper;
import com.smartpark.module.gate.ocr.PlateOcrResult;
import com.smartpark.module.gate.ocr.PlateOcrService;
import com.smartpark.module.member.entity.MonthlyCard;
import com.smartpark.module.member.mapper.MonthlyCardMapper;
import com.smartpark.module.message.entity.Notification;
import com.smartpark.module.message.mapper.NotificationMapper;
import com.smartpark.module.parking.entity.ChargeRule;
import com.smartpark.module.parking.entity.ParkingLot;
import com.smartpark.module.parking.entity.ParkingSpace;
import com.smartpark.module.parking.mapper.ParkingLotMapper;
import com.smartpark.module.parking.mapper.ParkingSpaceMapper;
import com.smartpark.module.parking.service.ParkingService;
import com.smartpark.module.reservation.entity.Reservation;
import com.smartpark.module.reservation.mapper.ReservationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GateService {

    private final PlateOcrService plateOcrService;
    private final ParkingService parkingService;
    private final ParkingLotMapper lotMapper;
    private final ParkingSpaceMapper spaceMapper;
    private final ParkingRecordMapper recordMapper;
    private final PlateAuditRecordMapper plateAuditMapper;
    private final ReservationMapper reservationMapper;
    private final VehicleMapper vehicleMapper;
    private final MonthlyCardMapper monthlyCardMapper;
    private final ParkingOrderMapper orderMapper;
    private final PaymentMapper paymentMapper;
    private final NotificationMapper notificationMapper;

    @Value("${smartpark.ocr.min-confidence:0.85}")
    private double minConfidence;

    private final ParkingFeeCalculator feeCalculator = new ParkingFeeCalculator();

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> recognizeAndProcess(Long lotId, MultipartFile file, String manualPlate) {
        ParkingLot lot = lotMapper.selectById(lotId);
        if (lot == null) {
            throw new BizException(404, "停车场不存在");
        }
        String savedImageUrl = null;
        PlateOcrResult ocrResult;

        if (file != null && !file.isEmpty()) {
            try {
                byte[] bytes = file.getBytes();
                savedImageUrl = saveCapture(bytes, file.getOriginalFilename());
                ocrResult = plateOcrService.recognize(bytes, file.getOriginalFilename());
            } catch (IOException ex) {
                throw new BizException("读取抓拍图片失败");
            }
        } else if (StringUtils.hasText(manualPlate)) {
            String plate = manualPlate.trim().toUpperCase();
            ocrResult = PlateOcrResult.builder()
                    .plateNumber(plate)
                    .plateColor(plate.length() == 8 ? "GREEN" : "BLUE")
                    .confidence(1.0)
                    .provider("manual")
                    .build();
        } else {
            throw new BizException("请上传抓拍图片或输入车牌号");
        }

        if (StringUtils.hasText(manualPlate)) {
            ocrResult.setPlateNumber(manualPlate.trim().toUpperCase());
            ocrResult.setConfidence(1.0);
        }

        String plateNumber = ocrResult.getPlateNumber();
        ParkingRecord activeRecord = recordMapper.selectOne(
                new LambdaQueryWrapper<ParkingRecord>()
                        .eq(ParkingRecord::getPlateNumber, plateNumber)
                        .eq(ParkingRecord::getStatus, "PARKING")
                        .orderByDesc(ParkingRecord::getEntryTime)
                        .last("LIMIT 1")
        );

        // 低置信度拦截转人工复核
        if (ocrResult.getConfidence() < minConfidence) {
            PlateAuditRecord audit = new PlateAuditRecord();
            audit.setLotId(lotId);
            audit.setRawPlate(plateNumber);
            audit.setConfidence(BigDecimal.valueOf(ocrResult.getConfidence()));
            audit.setCaptureImage(savedImageUrl);
            audit.setDirection(activeRecord == null ? "ENTRY" : "EXIT");
            audit.setReason(String.format("识别置信度 %.2f 低于阈值 %.2f", ocrResult.getConfidence(), minConfidence));
            audit.setStatus("PENDING");
            plateAuditMapper.insert(audit);

            Map<String, Object> pendingRes = new LinkedHashMap<>();
            pendingRes.put("action", "MANUAL_AUDIT");
            pendingRes.put("needManualAudit", true);
            pendingRes.put("gateOpen", false);
            pendingRes.put("message", "识别置信度较低，已转入【识别复核】队列等待人工确认");
            pendingRes.put("ocr", ocrResult);
            pendingRes.put("audit", audit);
            return pendingRes;
        }

        if (activeRecord == null) {
            return handleEntry(lot, ocrResult, savedImageUrl);
        }
        return handleExit(lot, activeRecord, ocrResult, savedImageUrl);
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> approveAudit(Long operatorId, Long auditId, String correctedPlate) {
        PlateAuditRecord audit = plateAuditMapper.selectById(auditId);
        if (audit == null) {
            throw new BizException(404, "复核记录不存在");
        }
        if (!"PENDING".equals(audit.getStatus())) {
            throw new BizException("该复核单已处理");
        }
        String finalPlate = StringUtils.hasText(correctedPlate)
                ? correctedPlate.trim().toUpperCase()
                : audit.getRawPlate();
        audit.setCorrectedPlate(finalPlate);
        audit.setOperatorId(operatorId);
        audit.setStatus("APPROVED");
        audit.setHandleTime(LocalDateTime.now());
        plateAuditMapper.updateById(audit);

        ParkingLot lot = lotMapper.selectById(audit.getLotId());
        PlateOcrResult ocr = PlateOcrResult.builder()
                .plateNumber(finalPlate)
                .plateColor(finalPlate.length() == 8 ? "GREEN" : "BLUE")
                .confidence(1.0)
                .provider("manual_audit")
                .build();
        ParkingRecord activeRecord = recordMapper.selectOne(
                new LambdaQueryWrapper<ParkingRecord>()
                        .eq(ParkingRecord::getPlateNumber, finalPlate)
                        .eq(ParkingRecord::getStatus, "PARKING")
                        .orderByDesc(ParkingRecord::getEntryTime)
                        .last("LIMIT 1")
        );
        return activeRecord == null
                ? handleEntry(lot, ocr, audit.getCaptureImage())
                : handleExit(lot, activeRecord, ocr, audit.getCaptureImage());
    }

    public List<PlateAuditRecord> listAudits(String status) {
        LambdaQueryWrapper<PlateAuditRecord> qw = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) qw.eq(PlateAuditRecord::getStatus, status);
        qw.orderByDesc(PlateAuditRecord::getId);
        return plateAuditMapper.selectList(qw);
    }

    private Map<String, Object> handleEntry(ParkingLot lot, PlateOcrResult ocr, String imageUrl) {
        String plate = ocr.getPlateNumber();
        Vehicle vehicle = vehicleMapper.selectOne(
                new LambdaQueryWrapper<Vehicle>().eq(Vehicle::getPlateNumber, plate).last("LIMIT 1")
        );

        // 优先匹配该车在当前停车场的有效预约
        Reservation activeRes = reservationMapper.selectOne(
                new LambdaQueryWrapper<Reservation>()
                        .eq(Reservation::getPlateNumber, plate)
                        .eq(Reservation::getLotId, lot.getId())
                        .eq(Reservation::getStatus, "CONFIRMED")
                        .orderByDesc(Reservation::getId)
                        .last("LIMIT 1")
        );

        ParkingSpace assignedSpace;
        boolean matchedReservation = false;
        if (activeRes != null && activeRes.getSpaceId() != null) {
            assignedSpace = spaceMapper.selectById(activeRes.getSpaceId());
            if (assignedSpace != null) {
                assignedSpace.setStatus("OCCUPIED");
                spaceMapper.updateById(assignedSpace);
            }
            activeRes.setStatus("USED");
            reservationMapper.updateById(activeRes);
            matchedReservation = true;
        } else {
            assignedSpace = spaceMapper.selectOne(
                    new LambdaQueryWrapper<ParkingSpace>()
                            .eq(ParkingSpace::getLotId, lot.getId())
                            .eq(ParkingSpace::getStatus, "FREE")
                            .orderByAsc(ParkingSpace::getId)
                            .last("LIMIT 1")
            );
            if (assignedSpace == null) {
                throw new BizException("当前停车场暂无空闲车位，无法放行");
            }
            assignedSpace.setStatus("OCCUPIED");
            int updated = spaceMapper.updateById(assignedSpace);
            if (updated == 0) {
                throw new BizException("车位分配冲突，请重试");
            }
            lotMapper.decrementAvailable(lot.getId());
        }

        ParkingRecord record = new ParkingRecord();
        record.setLotId(lot.getId());
        record.setSpaceId(assignedSpace != null ? assignedSpace.getId() : null);
        record.setVehicleId(vehicle != null ? vehicle.getId() : null);
        record.setPlateNumber(plate);
        record.setEntryTime(LocalDateTime.now());
        record.setEntryImage(imageUrl);
        record.setDurationMinutes(0L);
        record.setStatus("PARKING");
        recordMapper.insert(record);

        if (vehicle != null) {
            pushNotice(vehicle.getUserId(), "车辆已入场",
                    String.format("车辆 %s 已进入 %s（车位 %s），开始自动计时。",
                            plate, lot.getName(), assignedSpace != null ? assignedSpace.getSpaceNo() : "自动分配"),
                    "SYSTEM");
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("action", "ENTRY");
        result.put("gateOpen", true);
        result.put("message", matchedReservation ? "命中预约，自动抬杆放行" : "识别成功，自动分配车位并抬杆放行");
        result.put("ocr", ocr);
        result.put("matchedReservation", matchedReservation);
        result.put("spaceNo", assignedSpace != null ? assignedSpace.getSpaceNo() : null);
        result.put("record", record);
        return result;
    }

    private Map<String, Object> handleExit(ParkingLot lot, ParkingRecord record, PlateOcrResult ocr, String imageUrl) {
        LocalDateTime exitTime = LocalDateTime.now();
        long durationMinutes = Math.max(0L, Duration.between(record.getEntryTime(), exitTime).toMinutes());

        Vehicle vehicle = record.getVehicleId() != null
                ? vehicleMapper.selectById(record.getVehicleId())
                : vehicleMapper.selectOne(new LambdaQueryWrapper<Vehicle>()
                        .eq(Vehicle::getPlateNumber, record.getPlateNumber()).last("LIMIT 1"));

        String vehicleType = vehicle != null ? vehicle.getVehicleType() : "SMALL";
        ChargeRule rule = parkingService.findActiveRule(record.getLotId(), vehicleType);
        ParkingFeeCalculator.ChargeRuleSpec spec = rule != null
                ? ParkingFeeCalculator.ChargeRuleSpec.builder()
                        .freeMinutes(rule.getFreeMinutes())
                        .firstHourFee(rule.getFirstHourFee())
                        .extraHourFee(rule.getExtraHourFee())
                        .dailyCap(rule.getDailyCap())
                        .build()
                : ParkingFeeCalculator.ChargeRuleSpec.builder()
                        .freeMinutes(15)
                        .firstHourFee(new BigDecimal("6.00"))
                        .extraHourFee(new BigDecimal("3.00"))
                        .dailyCap(new BigDecimal("50.00"))
                        .build();

        List<ParkingFeeCalculator.PeriodTier> periodTiers = rule == null
                ? List.of()
                : parkingService.listRulePeriods(rule.getId()).stream()
                        .map(p -> ParkingFeeCalculator.PeriodTier.builder()
                                .startTime(p.getStartTime())
                                .endTime(p.getEndTime())
                                .hourlyFee(p.getHourlyFee())
                                .build())
                        .toList();
        BigDecimal originalAmount = feeCalculator.calculateWithPeriods(record.getEntryTime(), exitTime, spec, periodTiers);

        // 检查有效月卡免单
        LocalDate today = LocalDate.now();
        MonthlyCard activeCard = monthlyCardMapper.selectOne(
                new LambdaQueryWrapper<MonthlyCard>()
                        .eq(MonthlyCard::getPlateNumber, record.getPlateNumber())
                        .eq(MonthlyCard::getLotId, record.getLotId())
                        .eq(MonthlyCard::getStatus, "ACTIVE")
                        .le(MonthlyCard::getStartDate, today)
                        .ge(MonthlyCard::getEndDate, today)
                        .last("LIMIT 1")
        );

        boolean monthlyFree = activeCard != null;
        BigDecimal discountAmount = monthlyFree ? originalAmount : BigDecimal.ZERO;
        BigDecimal payAmount = monthlyFree ? BigDecimal.ZERO : originalAmount;
        boolean autoPaid = payAmount.compareTo(BigDecimal.ZERO) == 0;

        // 更新停车记录并释放车位
        record.setExitTime(exitTime);
        record.setExitImage(imageUrl);
        record.setDurationMinutes(durationMinutes);
        record.setStatus("LEFT");
        recordMapper.updateById(record);

        if (record.getSpaceId() != null) {
            ParkingSpace space = spaceMapper.selectById(record.getSpaceId());
            if (space != null) {
                space.setStatus("FREE");
                spaceMapper.updateById(space);
            }
        }
        lotMapper.incrementAvailable(record.getLotId());

        // 生成停车订单
        String orderNo = "P0" + exitTime.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%03d", (int) (Math.random() * 1000));
        ParkingOrder order = new ParkingOrder();
        order.setOrderNo(orderNo);
        order.setRecordId(record.getId());
        order.setUserId(vehicle != null ? vehicle.getUserId() : null);
        order.setLotId(record.getLotId());
        order.setPlateNumber(record.getPlateNumber());
        order.setDurationMinutes(durationMinutes);
        order.setOriginalAmount(originalAmount);
        order.setDiscountAmount(discountAmount);
        order.setPayAmount(payAmount);
        order.setIsMonthlyFree(monthlyFree ? 1 : 0);
        order.setStatus(autoPaid ? "PAID" : "UNPAID");
        if (autoPaid) {
            order.setPayTime(exitTime);
        }
        orderMapper.insert(order);

        if (autoPaid) {
            Payment payment = new Payment();
            payment.setOrderId(order.getId());
            payment.setOrderNo(orderNo);
            payment.setUserId(order.getUserId());
            payment.setPayChannel("FREE");
            payment.setTransactionNo("FREE" + UUID.randomUUID().toString().replace("-", "").substring(0, 14).toUpperCase());
            payment.setAmount(BigDecimal.ZERO);
            payment.setStatus("SUCCESS");
            payment.setPayTime(exitTime);
            paymentMapper.insert(payment);
        }

        if (vehicle != null) {
            String msg = monthlyFree
                    ? String.format("车辆 %s 已离场，命中有效月卡自动免单（原价 ¥%s），抬杆放行。", record.getPlateNumber(), originalAmount)
                    : autoPaid
                    ? String.format("车辆 %s 在免费时长内离场，应付 ¥0.00，已自动放行。", record.getPlateNumber())
                    : String.format("车辆 %s 已离场，停放 %d 分钟，待支付 ¥%s（订单号 %s）。",
                            record.getPlateNumber(), durationMinutes, payAmount, orderNo);
            pushNotice(vehicle.getUserId(), autoPaid ? "离场放行通知" : "停车待缴费通知", msg, "ORDER_PAY");
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("action", "EXIT");
        result.put("gateOpen", autoPaid);
        result.put("monthlyFree", monthlyFree);
        result.put("message", monthlyFree ? "有效月卡免单，自动抬杆放行"
                : autoPaid ? "免费时长内，自动抬杆放行"
                : "已生成待支付订单，请车主在小程序完成缴费");
        result.put("ocr", ocr);
        result.put("record", record);
        result.put("order", order);
        return result;
    }

    public List<ParkingRecord> listRecords(Long lotId, String plateNumber, String status) {
        LambdaQueryWrapper<ParkingRecord> qw = new LambdaQueryWrapper<>();
        if (lotId != null) qw.eq(ParkingRecord::getLotId, lotId);
        if (StringUtils.hasText(plateNumber)) qw.like(ParkingRecord::getPlateNumber, plateNumber.trim().toUpperCase());
        if (StringUtils.hasText(status)) qw.eq(ParkingRecord::getStatus, status);
        qw.orderByDesc(ParkingRecord::getEntryTime);
        return recordMapper.selectList(qw);
    }

    private void pushNotice(Long userId, String title, String content, String msgType) {
        Notification notice = new Notification();
        notice.setUserId(userId);
        notice.setTitle(title);
        notice.setContent(content);
        notice.setMsgType(msgType);
        notice.setIsRead(0);
        notificationMapper.insert(notice);
    }

    private String saveCapture(byte[] bytes, String originalFilename) throws IOException {
        Path dir = Paths.get("uploads", "captures");
        Files.createDirectories(dir);
        String ext = ".jpg";
        if (StringUtils.hasText(originalFilename) && originalFilename.contains(".")) {
            ext = originalFilename.substring(originalFilename.lastIndexOf('.'));
        }
        String name = UUID.randomUUID().toString().replace("-", "") + ext;
        Files.write(dir.resolve(name), bytes);
        return "/uploads/captures/" + name;
    }
}
