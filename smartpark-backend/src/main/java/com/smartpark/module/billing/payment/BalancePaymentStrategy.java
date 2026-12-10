package com.smartpark.module.billing.payment;

import com.smartpark.common.exception.BizException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 钱包余额支付策略骨架（后续业务阶段将注入 UserMapper/ConsumeRecordMapper 完成原子扣款与记账）。
 */
@Component
public class BalancePaymentStrategy implements PaymentStrategy {

    @Override
    public PaymentChannel channel() {
        return PaymentChannel.BALANCE;
    }

    @Override
    public PaymentReceipt pay(PaymentRequest request) {
        if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException("支付金额不合法");
        }
        String txNo = "BAL" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        return PaymentReceipt.builder()
                .channel(channel())
                .orderNo(request.getOrderNo())
                .transactionNo(txNo)
                .paidAmount(request.getAmount())
                .payTime(LocalDateTime.now())
                .message("钱包余额扣款成功")
                .build();
    }
}
