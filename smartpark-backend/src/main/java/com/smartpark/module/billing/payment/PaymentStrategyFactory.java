package com.smartpark.module.billing.payment;

import com.smartpark.common.exception.BizException;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class PaymentStrategyFactory {

    private final Map<PaymentChannel, PaymentStrategy> strategies = new EnumMap<>(PaymentChannel.class);

    public PaymentStrategyFactory(List<PaymentStrategy> strategyList) {
        for (PaymentStrategy strategy : strategyList) {
            strategies.put(strategy.channel(), strategy);
        }
    }

    public PaymentStrategy get(PaymentChannel channel) {
        PaymentStrategy strategy = strategies.get(channel);
        if (strategy == null) {
            throw new BizException("不支持的支付渠道: " + channel);
        }
        return strategy;
    }
}
