package com.smartpark.module.billing.payment;

public enum PaymentChannel {
    /** 钱包余额支付 */
    BALANCE,
    /** 模拟微信支付确认（零商户号演示闭环） */
    WECHAT_SIMULATED,
    /** 月卡免单或免费时长内 0 元直通 */
    FREE
}
