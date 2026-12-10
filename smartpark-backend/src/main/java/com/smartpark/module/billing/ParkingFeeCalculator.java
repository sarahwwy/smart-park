package com.smartpark.module.billing;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * 智慧停车自动计费引擎：
 * 支持免费时长、首小时费率、超时按小时向上取整、按 24 小时分段单日封顶、月卡免单与优惠券抵扣。
 */
public class ParkingFeeCalculator {

    private static final long MINUTES_PER_DAY = 1440L;

    public BigDecimal calculate(LocalDateTime entryTime, LocalDateTime exitTime, ChargeRuleSpec rule) {
        if (entryTime == null || exitTime == null || rule == null) {
            throw new IllegalArgumentException("计费参数不能为空");
        }
        if (exitTime.isBefore(entryTime)) {
            throw new IllegalArgumentException("离场时间不能早于入场时间");
        }
        long totalMinutes = Duration.between(entryTime, exitTime).toMinutes();
        if (totalMinutes <= rule.getFreeMinutes()) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        long fullDays = totalMinutes / MINUTES_PER_DAY;
        long remainMinutes = totalMinutes % MINUTES_PER_DAY;

        BigDecimal totalFee = rule.getDailyCap().multiply(BigDecimal.valueOf(fullDays));
        if (remainMinutes > 0) {
            long billedHours = (remainMinutes + 59) / 60;
            BigDecimal dayFee = rule.getFirstHourFee();
            if (billedHours > 1) {
                dayFee = dayFee.add(rule.getExtraHourFee().multiply(BigDecimal.valueOf(billedHours - 1)));
            }
            totalFee = totalFee.add(dayFee.min(rule.getDailyCap()));
        }
        return totalFee.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 计算优惠券抵扣后的实付金额。
     *
     * @param originalAmount 原价
     * @param couponType     FREE / DISCOUNT / DEDUCT
     * @param discountValue  折扣值(如 0.75 表示 7.5 折) 或 满减金额
     * @param minAmount      使用门槛
     */
    public BigDecimal applyCoupon(BigDecimal originalAmount, String couponType,
                                  BigDecimal discountValue, BigDecimal minAmount) {
        if (originalAmount.compareTo(BigDecimal.ZERO) <= 0 || couponType == null) {
            return originalAmount.setScale(2, RoundingMode.HALF_UP);
        }
        if (minAmount != null && originalAmount.compareTo(minAmount) < 0) {
            throw new IllegalArgumentException("订单金额未达到优惠券使用门槛");
        }
        BigDecimal payAmount = switch (couponType.toUpperCase()) {
            case "FREE" -> BigDecimal.ZERO;
            case "DISCOUNT" -> originalAmount.multiply(discountValue);
            case "DEDUCT" -> originalAmount.subtract(discountValue).max(BigDecimal.ZERO);
            default -> originalAmount;
        };
        return payAmount.setScale(2, RoundingMode.HALF_UP);
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChargeRuleSpec {
        private int freeMinutes;
        private BigDecimal firstHourFee;
        private BigDecimal extraHourFee;
        private BigDecimal dailyCap;
    }
}
