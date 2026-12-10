package com.smartpark.module.billing.payment;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface PaymentStrategy {

    PaymentChannel channel();

    PaymentReceipt pay(PaymentRequest request);

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    class PaymentRequest {
        private Long userId;
        private String orderNo;
        private BigDecimal amount;
        private String description;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    class PaymentReceipt {
        private PaymentChannel channel;
        private String orderNo;
        private String transactionNo;
        private BigDecimal paidAmount;
        private LocalDateTime payTime;
        private String message;
    }
}
