package com.smartpark.module.billing.payment;

import com.smartpark.common.exception.BizException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 模拟微信支付确认策略：无需微信商户号，前端确认弹窗提交后即生成沙箱支付流水并完成订单核销。
 */
@Component
public class SimulatedWechatPaymentStrategy implements PaymentStrategy {

    @Override
    public PaymentChannel channel() {
        return PaymentChannel.WECHAT_SIMULATED;
    }

    @Override
    public PaymentReceipt pay(PaymentRequest request) {
        if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException("支付金额不合法");
        }
        String txNo = "WXSIM" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        return PaymentReceipt.builder()
                .channel(channel())
                .orderNo(request.getOrderNo())
                .transactionNo(txNo)
                .paidAmount(request.getAmount())
                .payTime(LocalDateTime.now())
                .message("模拟微信支付确认成功")
                .build();
    }
}
