package com.smartpark.module.billing.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpark.common.exception.BizException;
import com.smartpark.module.auth.entity.AppUser;
import com.smartpark.module.auth.mapper.AppUserMapper;
import com.smartpark.module.billing.ParkingFeeCalculator;
import com.smartpark.module.billing.entity.ParkingOrder;
import com.smartpark.module.billing.entity.Payment;
import com.smartpark.module.billing.entity.RefundAudit;
import com.smartpark.module.billing.mapper.ParkingOrderMapper;
import com.smartpark.module.billing.mapper.PaymentMapper;
import com.smartpark.module.billing.mapper.RefundAuditMapper;
import com.smartpark.module.billing.payment.PaymentChannel;
import com.smartpark.module.billing.payment.PaymentStrategy;
import com.smartpark.module.billing.payment.PaymentStrategyFactory;
import com.smartpark.module.gate.entity.ParkingRecord;
import com.smartpark.module.gate.mapper.ParkingRecordMapper;
import com.smartpark.module.member.entity.ConsumeRecord;
import com.smartpark.module.member.entity.Coupon;
import com.smartpark.module.member.entity.RechargeRecord;
import com.smartpark.module.member.entity.UserCoupon;
import com.smartpark.module.member.mapper.ConsumeRecordMapper;
import com.smartpark.module.member.mapper.CouponMapper;
import com.smartpark.module.member.mapper.RechargeRecordMapper;
import com.smartpark.module.member.mapper.UserCouponMapper;
import com.smartpark.module.message.entity.Notification;
import com.smartpark.module.message.mapper.NotificationMapper;
import com.smartpark.module.parking.entity.ParkingSpace;
import com.smartpark.module.parking.mapper.ParkingSpaceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class OrderPaymentService {

    private final ParkingOrderMapper orderMapper;
    private final PaymentMapper paymentMapper;
    private final RefundAuditMapper refundAuditMapper;
    private final ParkingRecordMapper recordMapper;
    private final ParkingSpaceMapper spaceMapper;
    private final RechargeRecordMapper rechargeRecordMapper;
    private final AppUserMapper userMapper;
    private final UserCouponMapper userCouponMapper;
    private final CouponMapper couponMapper;
    private final ConsumeRecordMapper consumeRecordMapper;
    private final NotificationMapper notificationMapper;
    private final PaymentStrategyFactory paymentStrategyFactory;

    private final ParkingFeeCalculator feeCalculator = new ParkingFeeCalculator();

    public List<ParkingOrder> listUserOrders(Long userId, String status) {
        LambdaQueryWrapper<ParkingOrder> qw = new LambdaQueryWrapper<ParkingOrder>()
                .eq(ParkingOrder::getUserId, userId);
        if (StringUtils.hasText(status) && !"ALL".equalsIgnoreCase(status)) {
            qw.eq(ParkingOrder::getStatus, status);
        }
        qw.orderByDesc(ParkingOrder::getId);
        return orderMapper.selectList(qw);
    }

    public List<ParkingOrder> listAllOrders(String status, String plateNumber) {
        LambdaQueryWrapper<ParkingOrder> qw = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) qw.eq(ParkingOrder::getStatus, status);
        if (StringUtils.hasText(plateNumber)) qw.like(ParkingOrder::getPlateNumber, plateNumber.trim().toUpperCase());
        qw.orderByDesc(ParkingOrder::getId);
        return orderMapper.selectList(qw);
    }

    public List<Payment> listAllPayments(String orderNo) {
        LambdaQueryWrapper<Payment> qw = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(orderNo)) qw.like(Payment::getOrderNo, orderNo.trim());
        qw.orderByDesc(Payment::getId);
        return paymentMapper.selectList(qw);
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> payOrder(Long userId, Long orderId, String channelStr, Long userCouponId) {
        ParkingOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(404, "停车订单不存在");
        }
        if (order.getUserId() != null && !order.getUserId().equals(userId)) {
            throw new BizException(403, "无权支付他人订单");
        }
        if (!"UNPAID".equals(order.getStatus())) {
            throw new BizException("该订单当前状态无需支付: " + order.getStatus());
        }

        BigDecimal originalAmount = order.getOriginalAmount();
        BigDecimal finalPayAmount = originalAmount;
        BigDecimal discountAmount = BigDecimal.ZERO;
        UserCoupon usedCoupon = null;

        if (userCouponId != null) {
            usedCoupon = userCouponMapper.selectById(userCouponId);
            if (usedCoupon == null || !usedCoupon.getUserId().equals(userId) || !"UNUSED".equals(usedCoupon.getStatus())) {
                throw new BizException("所选优惠券不可用");
            }
            Coupon tpl = couponMapper.selectById(usedCoupon.getCouponId());
            LocalDate today = LocalDate.now();
            if (tpl == null || today.isBefore(tpl.getValidStart()) || today.isAfter(tpl.getValidEnd())) {
                throw new BizException("优惠券不在有效期内");
            }
            try {
                finalPayAmount = feeCalculator.applyCoupon(originalAmount, tpl.getCouponType(), tpl.getDiscountValue(), tpl.getMinAmount());
            } catch (IllegalArgumentException ex) {
                throw new BizException(ex.getMessage());
            }
            discountAmount = originalAmount.subtract(finalPayAmount);
        }

        PaymentChannel channel = StringUtils.hasText(channelStr)
                ? PaymentChannel.valueOf(channelStr.trim().toUpperCase())
                : PaymentChannel.BALANCE;

        LocalDateTime payTime = LocalDateTime.now();
        PaymentStrategy.PaymentReceipt receipt;

        if (finalPayAmount.compareTo(BigDecimal.ZERO) == 0) {
            receipt = PaymentStrategy.PaymentReceipt.builder()
                    .channel(PaymentChannel.FREE)
                    .orderNo(order.getOrderNo())
                    .transactionNo("COUPONFREE" + System.currentTimeMillis())
                    .paidAmount(BigDecimal.ZERO)
                    .payTime(payTime)
                    .message("优惠券全额抵扣成功")
                    .build();
        } else {
            if (channel == PaymentChannel.BALANCE) {
                AppUser user = userMapper.selectById(userId);
                if (user == null) {
                    throw new BizException(404, "用户不存在");
                }
                BigDecimal before = user.getBalance();
                int affected = userMapper.deductBalance(userId, finalPayAmount);
                if (affected == 0) {
                    throw new BizException("钱包余额不足，请先充值或切换模拟微信支付");
                }
                ConsumeRecord consume = new ConsumeRecord();
                consume.setUserId(userId);
                consume.setBizType("PARKING");
                consume.setBizNo(order.getOrderNo());
                consume.setAmount(finalPayAmount);
                consume.setBalanceBefore(before);
                consume.setBalanceAfter(before.subtract(finalPayAmount));
                consumeRecordMapper.insert(consume);
            }
            receipt = paymentStrategyFactory.get(channel).pay(
                    PaymentStrategy.PaymentRequest.builder()
                            .userId(userId)
                            .orderNo(order.getOrderNo())
                            .amount(finalPayAmount)
                            .description("停车订单缴费 " + order.getOrderNo())
                            .build()
            );
        }

        if (usedCoupon != null) {
            usedCoupon.setStatus("USED");
            usedCoupon.setUseTime(payTime);
            usedCoupon.setOrderId(order.getId());
            userCouponMapper.updateById(usedCoupon);
        }

        order.setUserId(userId);
        order.setDiscountAmount(discountAmount);
        order.setPayAmount(finalPayAmount);
        order.setUserCouponId(userCouponId);
        order.setStatus("PAID");
        order.setPayTime(payTime);
        orderMapper.updateById(order);

        Payment payment = new Payment();
        payment.setOrderId(order.getId());
        payment.setOrderNo(order.getOrderNo());
        payment.setUserId(userId);
        payment.setPayChannel(receipt.getChannel().name());
        payment.setTransactionNo(receipt.getTransactionNo());
        payment.setAmount(finalPayAmount);
        payment.setStatus("SUCCESS");
        payment.setPayTime(payTime);
        paymentMapper.insert(payment);

        Notification notice = new Notification();
        notice.setUserId(userId);
        notice.setTitle("停车缴费成功");
        notice.setContent(String.format("订单 %s 已支付 ¥%s（%s），祝您一路顺风。",
                order.getOrderNo(), finalPayAmount, receipt.getMessage()));
        notice.setMsgType("ORDER_PAY");
        notice.setIsRead(0);
        notificationMapper.insert(notice);

        // 若停放的是业主共享车位，按 70% 自动分账到业主钱包
        if (finalPayAmount.compareTo(BigDecimal.ZERO) > 0 && order.getRecordId() != null) {
            ParkingRecord rec = recordMapper.selectById(order.getRecordId());
            if (rec != null && rec.getSpaceId() != null) {
                ParkingSpace sp = spaceMapper.selectById(rec.getSpaceId());
                if (sp != null && Integer.valueOf(1).equals(sp.getIsShared()) && sp.getOwnerUserId() != null) {
                    BigDecimal shareAmount = finalPayAmount.multiply(new BigDecimal("0.70"))
                            .setScale(2, java.math.RoundingMode.HALF_UP);
                    AppUser owner = userMapper.selectById(sp.getOwnerUserId());
                    if (owner != null && shareAmount.compareTo(BigDecimal.ZERO) > 0) {
                        BigDecimal before = owner.getBalance();
                        userMapper.addBalance(owner.getId(), shareAmount);
                        RechargeRecord rr = new RechargeRecord();
                        rr.setUserId(owner.getId());
                        rr.setAmount(shareAmount);
                        rr.setBalanceBefore(before);
                        rr.setBalanceAfter(before.add(shareAmount));
                        rr.setChannel("SHARING_REVENUE");
                        rechargeRecordMapper.insert(rr);
                    }
                }
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("order", order);
        result.put("receipt", receipt);
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public RefundAudit refundOrder(Long operatorId, Long orderId, String reason) {
        ParkingOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(404, "停车订单不存在");
        }
        if (!"PAID".equals(order.getStatus())) {
            throw new BizException("仅支持对已支付订单执行退款");
        }
        BigDecimal amount = order.getPayAmount() != null ? order.getPayAmount() : BigDecimal.ZERO;
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException("该订单实付金额为 0，无需退款");
        }

        Payment origPay = paymentMapper.selectOne(
                new LambdaQueryWrapper<Payment>()
                        .eq(Payment::getOrderId, order.getId())
                        .eq(Payment::getStatus, "SUCCESS")
                        .orderByDesc(Payment::getId)
                        .last("LIMIT 1")
        );
        String channel = origPay != null ? origPay.getPayChannel() : "BALANCE";
        if ("BALANCE".equalsIgnoreCase(channel) && order.getUserId() != null) {
            userMapper.addBalance(order.getUserId(), amount);
        }

        order.setStatus("REFUNDED");
        orderMapper.updateById(order);

        Payment refundTx = new Payment();
        refundTx.setOrderId(order.getId());
        refundTx.setOrderNo(order.getOrderNo());
        refundTx.setUserId(order.getUserId());
        refundTx.setPayChannel(channel);
        refundTx.setTransactionNo("REF" + System.currentTimeMillis());
        refundTx.setAmount(amount.negate());
        refundTx.setStatus("REFUNDED");
        refundTx.setPayTime(LocalDateTime.now());
        paymentMapper.insert(refundTx);

        RefundAudit audit = new RefundAudit();
        audit.setOrderId(order.getId());
        audit.setOrderNo(order.getOrderNo());
        audit.setUserId(order.getUserId());
        audit.setRefundAmount(amount);
        audit.setRefundChannel(channel);
        audit.setReason(StringUtils.hasText(reason) ? reason.trim() : "管理员操作退款");
        audit.setOperatorId(operatorId);
        audit.setStatus("SUCCESS");
        refundAuditMapper.insert(audit);

        if (order.getUserId() != null) {
            Notification notice = new Notification();
            notice.setUserId(order.getUserId());
            notice.setTitle("订单退款到账通知");
            notice.setContent(String.format("订单 %s 已退款 ¥%s（%s），原因：%s",
                    order.getOrderNo(), amount, "BALANCE".equalsIgnoreCase(channel) ? "已退回钱包余额" : "原路退回", audit.getReason()));
            notice.setMsgType("ORDER_PAY");
            notice.setIsRead(0);
            notificationMapper.insert(notice);
        }
        return audit;
    }

    public List<RefundAudit> listRefundAudits() {
        return refundAuditMapper.selectList(new LambdaQueryWrapper<RefundAudit>().orderByDesc(RefundAudit::getId));
    }
}
