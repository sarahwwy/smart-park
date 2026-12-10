package com.smartpark.module.billing;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ParkingFeeCalculatorTest {

    private final ParkingFeeCalculator calculator = new ParkingFeeCalculator();

    private final ParkingFeeCalculator.ChargeRuleSpec rule = ParkingFeeCalculator.ChargeRuleSpec.builder()
            .freeMinutes(15)
            .firstHourFee(new BigDecimal("6.00"))
            .extraHourFee(new BigDecimal("3.00"))
            .dailyCap(new BigDecimal("50.00"))
            .build();

    @Test
    void withinFreeMinutesReturnsZero() {
        LocalDateTime entry = LocalDateTime.of(2026, 12, 10, 10, 0);
        LocalDateTime exit = entry.plusMinutes(15);
        assertEquals(new BigDecimal("0.00"), calculator.calculate(entry, exit, rule));
    }

    @Test
    void firstHourAndExtraHoursRoundUp() {
        LocalDateTime entry = LocalDateTime.of(2026, 12, 10, 10, 0);
        // 2 hours 25 minutes -> 3 billed hours => 6 + 3 * 2 = 12.00
        LocalDateTime exit = entry.plusHours(2).plusMinutes(25);
        assertEquals(new BigDecimal("12.00"), calculator.calculate(entry, exit, rule));
    }

    @Test
    void singleDayCapApplies() {
        LocalDateTime entry = LocalDateTime.of(2026, 12, 10, 8, 0);
        // 20 hours => 6 + 19 * 3 = 63 -> capped at 50.00
        LocalDateTime exit = entry.plusHours(20);
        assertEquals(new BigDecimal("50.00"), calculator.calculate(entry, exit, rule));
    }

    @Test
    void crossMultiDayCapsPer24Hours() {
        LocalDateTime entry = LocalDateTime.of(2026, 12, 10, 8, 0);
        // 1 full day (50) + 2 hours (6 + 3 = 9) = 59.00
        LocalDateTime exit = entry.plusHours(26);
        assertEquals(new BigDecimal("59.00"), calculator.calculate(entry, exit, rule));
    }

    @Test
    void couponDiscountAndFreeCalculation() {
        BigDecimal discounted = calculator.applyCoupon(
                new BigDecimal("20.00"), "DISCOUNT", new BigDecimal("0.75"), new BigDecimal("20.00"));
        assertEquals(new BigDecimal("15.00"), discounted);

        BigDecimal free = calculator.applyCoupon(
                new BigDecimal("18.50"), "FREE", BigDecimal.ZERO, BigDecimal.ZERO);
        assertEquals(new BigDecimal("0.00"), free);

        assertThrows(IllegalArgumentException.class, () ->
                calculator.applyCoupon(new BigDecimal("10.00"), "DISCOUNT", new BigDecimal("0.75"), new BigDecimal("20.00")));
    }

    @Test
    void periodBasedPeakAndOffPeakBilling() {
        var periods = java.util.List.of(
                ParkingFeeCalculator.PeriodTier.builder()
                        .startTime(java.time.LocalTime.of(8, 0))
                        .endTime(java.time.LocalTime.of(20, 0))
                        .hourlyFee(new BigDecimal("8.00"))
                        .build(),
                ParkingFeeCalculator.PeriodTier.builder()
                        .startTime(java.time.LocalTime.of(20, 0))
                        .endTime(java.time.LocalTime.of(8, 0))
                        .hourlyFee(new BigDecimal("2.00"))
                        .build()
        );
        // 19:00 -> 21:00 (2 hours: 19:00 peak 8.00 + 20:00 off-peak 2.00 = 10.00)
        LocalDateTime entry = LocalDateTime.of(2026, 12, 10, 19, 0);
        LocalDateTime exit = LocalDateTime.of(2026, 12, 10, 21, 0);
        assertEquals(new BigDecimal("10.00"), calculator.calculateWithPeriods(entry, exit, rule, periods));
    }
}
