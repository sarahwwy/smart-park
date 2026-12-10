package com.smartpark.module.analytics.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpark.module.billing.entity.ParkingOrder;
import com.smartpark.module.billing.mapper.ParkingOrderMapper;
import com.smartpark.module.gate.entity.ParkingRecord;
import com.smartpark.module.gate.mapper.ParkingRecordMapper;
import com.smartpark.module.member.entity.MonthlyCard;
import com.smartpark.module.member.mapper.MonthlyCardMapper;
import com.smartpark.module.parking.entity.ParkingLot;
import com.smartpark.module.parking.mapper.ParkingLotMapper;
import com.smartpark.module.reservation.entity.Reservation;
import com.smartpark.module.reservation.mapper.ReservationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private static final DateTimeFormatter MM_DD = DateTimeFormatter.ofPattern("MM-dd");

    private final ParkingLotMapper lotMapper;
    private final ParkingRecordMapper recordMapper;
    private final ParkingOrderMapper orderMapper;
    private final MonthlyCardMapper monthlyCardMapper;
    private final ReservationMapper reservationMapper;

    public Map<String, Object> overview() {
        List<ParkingLot> lots = lotMapper.selectList(null);
        List<ParkingOrder> allOrders = orderMapper.selectList(null);

        LocalDate today = LocalDate.now();
        long parkingVehicles = recordMapper.selectCount(
                new LambdaQueryWrapper<ParkingRecord>().eq(ParkingRecord::getStatus, "PARKING")
        );
        long activeMonthlyCards = monthlyCardMapper.selectCount(
                new LambdaQueryWrapper<MonthlyCard>()
                        .eq(MonthlyCard::getStatus, "ACTIVE")
                        .ge(MonthlyCard::getEndDate, today)
        );

        int totalSpaces = lots.stream().mapToInt(l -> l.getTotalSpaces() != null ? l.getTotalSpaces() : 0).sum();
        int availableSpaces = lots.stream().mapToInt(l -> l.getAvailableSpaces() != null ? l.getAvailableSpaces() : 0).sum();
        int usedSpaces = Math.max(0, totalSpaces - availableSpaces);
        BigDecimal usageRate = totalSpaces == 0
                ? BigDecimal.ZERO
                : BigDecimal.valueOf(usedSpaces * 100.0 / totalSpaces).setScale(1, RoundingMode.HALF_UP);

        BigDecimal todayIncome = allOrders.stream()
                .filter(o -> "PAID".equals(o.getStatus()) && o.getPayTime() != null && o.getPayTime().toLocalDate().equals(today))
                .map(o -> o.getPayAmount() != null ? o.getPayAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long openCount = lots.stream().filter(l -> "OPEN".equals(l.getStatus())).count();
        long pausedCount = lots.stream().filter(l -> "PAUSED".equals(l.getStatus())).count();
        long maintenanceCount = lots.stream().filter(l -> "MAINTENANCE".equals(l.getStatus())).count();

        List<Map<String, Object>> lotUsage = new ArrayList<>();
        for (ParkingLot lot : lots) {
            int total = lot.getTotalSpaces() != null ? lot.getTotalSpaces() : 0;
            int free = lot.getAvailableSpaces() != null ? lot.getAvailableSpaces() : 0;
            lotUsage.add(Map.of(
                    "name", lot.getName(),
                    "used", Math.max(0, total - free),
                    "free", free
            ));
        }

        // 近 7 天收入与订单趋势（补齐零值）
        List<String> dates = new ArrayList<>();
        List<BigDecimal> dailyIncome = new ArrayList<>();
        List<Long> dailyTotalOrders = new ArrayList<>();
        List<Long> dailyPaidOrders = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            dates.add(d.format(MM_DD));
            BigDecimal income = allOrders.stream()
                    .filter(o -> "PAID".equals(o.getStatus()) && o.getPayTime() != null && o.getPayTime().toLocalDate().equals(d))
                    .map(o -> o.getPayAmount() != null ? o.getPayAmount() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            long totalOrd = allOrders.stream()
                    .filter(o -> o.getCreateTime() != null && o.getCreateTime().toLocalDate().equals(d))
                    .count();
            long paidOrd = allOrders.stream()
                    .filter(o -> "PAID".equals(o.getStatus()) && o.getCreateTime() != null && o.getCreateTime().toLocalDate().equals(d))
                    .count();
            dailyIncome.add(income.setScale(2, RoundingMode.HALF_UP));
            dailyTotalOrders.add(totalOrd);
            dailyPaidOrders.add(paidOrd);
        }

        Map<String, Object> kpis = new LinkedHashMap<>();
        kpis.put("todayIncome", todayIncome.setScale(2, RoundingMode.HALF_UP));
        kpis.put("parkingVehicles", parkingVehicles);
        kpis.put("monthlyCardUsers", activeMonthlyCards);
        kpis.put("spaceUsageRate", usageRate);
        kpis.put("totalLots", lots.size());
        kpis.put("totalSpaces", totalSpaces);
        kpis.put("availableSpaces", availableSpaces);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("kpis", kpis);
        res.put("lotStatusDistribution", List.of(
                Map.of("name", "正常营业", "value", openCount),
                Map.of("name", "暂停营业", "value", pausedCount),
                Map.of("name", "维护中", "value", maintenanceCount)
        ));
        res.put("lotUsage", lotUsage);
        res.put("trend7d", Map.of(
                "dates", dates,
                "income", dailyIncome,
                "totalOrders", dailyTotalOrders,
                "paidOrders", dailyPaidOrders
        ));
        return res;
    }

    public Map<String, Object> orderAnalytics(Long lotId, LocalDate startDate, LocalDate endDate) {
        LocalDate end = endDate != null ? endDate : LocalDate.now();
        LocalDate start = startDate != null ? startDate : end.minusDays(6);
        LocalDateTime startDt = start.atStartOfDay();
        LocalDateTime endDt = end.plusDays(1).atStartOfDay();

        LambdaQueryWrapper<ParkingOrder> qw = new LambdaQueryWrapper<>();
        if (lotId != null) qw.eq(ParkingOrder::getLotId, lotId);
        qw.ge(ParkingOrder::getCreateTime, startDt).lt(ParkingOrder::getCreateTime, endDt);
        List<ParkingOrder> orders = orderMapper.selectList(qw);

        long unpaid = orders.stream().filter(o -> "UNPAID".equals(o.getStatus())).count();
        long paid = orders.stream().filter(o -> "PAID".equals(o.getStatus())).count();
        long cancelled = orders.stream().filter(o -> "CANCELLED".equals(o.getStatus())).count();
        long refunded = orders.stream().filter(o -> "REFUNDED".equals(o.getStatus())).count();

        BigDecimal totalRevenue = orders.stream()
                .filter(o -> "PAID".equals(o.getStatus()))
                .map(o -> o.getPayAmount() != null ? o.getPayAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal avgOrderAmount = paid == 0
                ? BigDecimal.ZERO
                : totalRevenue.divide(BigDecimal.valueOf(paid), 2, RoundingMode.HALF_UP);

        LocalDate today = LocalDate.now();
        long todayOrders = orders.stream()
                .filter(o -> o.getCreateTime() != null && o.getCreateTime().toLocalDate().equals(today)).count();
        BigDecimal todayIncome = orders.stream()
                .filter(o -> "PAID".equals(o.getStatus()) && o.getPayTime() != null && o.getPayTime().toLocalDate().equals(today))
                .map(o -> o.getPayAmount() != null ? o.getPayAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<String> dates = new ArrayList<>();
        List<Long> dailyTotal = new ArrayList<>();
        List<Long> dailyPaid = new ArrayList<>();
        List<BigDecimal> dailyRevenue = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            LocalDate cur = d;
            dates.add(cur.format(MM_DD));
            dailyTotal.add(orders.stream().filter(o -> o.getCreateTime() != null && o.getCreateTime().toLocalDate().equals(cur)).count());
            dailyPaid.add(orders.stream().filter(o -> "PAID".equals(o.getStatus()) && o.getCreateTime() != null && o.getCreateTime().toLocalDate().equals(cur)).count());
            dailyRevenue.add(orders.stream()
                    .filter(o -> "PAID".equals(o.getStatus()) && o.getCreateTime() != null && o.getCreateTime().toLocalDate().equals(cur))
                    .map(o -> o.getPayAmount() != null ? o.getPayAmount() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .setScale(2, RoundingMode.HALF_UP));
        }

        // 金额区间分布
        long b0 = 0, b1 = 0, b2 = 0, b3 = 0, b4 = 0;
        for (ParkingOrder o : orders) {
            BigDecimal amt = o.getPayAmount() != null ? o.getPayAmount() : BigDecimal.ZERO;
            if (amt.compareTo(BigDecimal.ZERO) == 0) b0++;
            else if (amt.compareTo(BigDecimal.TEN) < 0) b1++;
            else if (amt.compareTo(new BigDecimal("20")) < 0) b2++;
            else if (amt.compareTo(new BigDecimal("50")) < 0) b3++;
            else b4++;
        }

        Map<String, Object> kpis = new LinkedHashMap<>();
        kpis.put("totalOrders", orders.size());
        kpis.put("unpaidOrders", unpaid);
        kpis.put("paidOrders", paid);
        kpis.put("totalRevenue", totalRevenue.setScale(2, RoundingMode.HALF_UP));
        kpis.put("avgOrderAmount", avgOrderAmount);
        kpis.put("todayOrders", todayOrders);
        kpis.put("todayIncome", todayIncome.setScale(2, RoundingMode.HALF_UP));

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("kpis", kpis);
        res.put("statusDistribution", List.of(
                Map.of("name", "待支付", "value", unpaid),
                Map.of("name", "已支付", "value", paid),
                Map.of("name", "已取消", "value", cancelled),
                Map.of("name", "已退款", "value", refunded)
        ));
        res.put("dailyTrend", Map.of(
                "dates", dates,
                "totalOrders", dailyTotal,
                "paidOrders", dailyPaid,
                "revenue", dailyRevenue
        ));
        res.put("amountBuckets", Map.of(
                "labels", List.of("0元免单", "0-10元", "10-20元", "20-50元", "50元以上"),
                "counts", List.of(b0, b1, b2, b3, b4)
        ));
        return res;
    }

    public Map<String, Object> recordAnalytics(Long lotId, int days) {
        int span = Math.max(1, Math.min(days, 30));
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(span - 1L);

        LambdaQueryWrapper<ParkingRecord> qw = new LambdaQueryWrapper<>();
        if (lotId != null) qw.eq(ParkingRecord::getLotId, lotId);
        qw.ge(ParkingRecord::getEntryTime, start.atStartOfDay());
        List<ParkingRecord> records = recordMapper.selectList(qw);

        List<String> dates = new ArrayList<>();
        List<Long> entries = new ArrayList<>();
        List<Long> exits = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            LocalDate cur = d;
            dates.add(cur.format(MM_DD));
            entries.add(records.stream().filter(r -> r.getEntryTime() != null && r.getEntryTime().toLocalDate().equals(cur)).count());
            exits.add(records.stream().filter(r -> r.getExitTime() != null && r.getExitTime().toLocalDate().equals(cur)).count());
        }

        long d1 = 0, d2 = 0, d3 = 0, d4 = 0, d5 = 0;
        long[] hourly = new long[24];
        for (ParkingRecord r : records) {
            if (r.getEntryTime() != null) {
                hourly[r.getEntryTime().getHour()]++;
            }
            long mins = r.getDurationMinutes() != null ? r.getDurationMinutes() : 0;
            if (mins <= 15) d1++;
            else if (mins <= 60) d2++;
            else if (mins <= 180) d3++;
            else if (mins <= 360) d4++;
            else d5++;
        }
        List<String> hours = new ArrayList<>();
        List<Long> hourCounts = new ArrayList<>();
        for (int h = 0; h < 24; h++) {
            hours.add(String.format("%02d时", h));
            hourCounts.add(hourly[h]);
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("totalRecords", records.size());
        res.put("dailyTraffic", Map.of("dates", dates, "entries", entries, "exits", exits));
        res.put("durationBuckets", Map.of(
                "labels", List.of("≤15分", "15-60分", "1-3小时", "3-6小时", ">6小时"),
                "counts", List.of(d1, d2, d3, d4, d5)
        ));
        res.put("hourlyPeak", Map.of("hours", hours, "counts", hourCounts));
        return res;
    }

    public Map<String, Object> reservationAnalytics(Long lotId, int days) {
        int span = Math.max(1, Math.min(days, 30));
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(span - 1L);

        LambdaQueryWrapper<Reservation> qw = new LambdaQueryWrapper<>();
        if (lotId != null) qw.eq(Reservation::getLotId, lotId);
        qw.ge(Reservation::getReserveTime, start.atStartOfDay());
        List<Reservation> list = reservationMapper.selectList(qw);

        long total = list.size();
        long confirmed = list.stream().filter(r -> "CONFIRMED".equals(r.getStatus())).count();
        long used = list.stream().filter(r -> "USED".equals(r.getStatus())).count();
        long cancelled = list.stream().filter(r -> "CANCELLED".equals(r.getStatus())).count();
        long expired = list.stream().filter(r -> "EXPIRED".equals(r.getStatus())).count();

        BigDecimal fulfillRate = total == 0 ? BigDecimal.ZERO : BigDecimal.valueOf(used * 100.0 / total).setScale(1, RoundingMode.HALF_UP);
        BigDecimal cancelRate = total == 0 ? BigDecimal.ZERO : BigDecimal.valueOf(cancelled * 100.0 / total).setScale(1, RoundingMode.HALF_UP);
        BigDecimal expireRate = total == 0 ? BigDecimal.ZERO : BigDecimal.valueOf(expired * 100.0 / total).setScale(1, RoundingMode.HALF_UP);

        List<String> dates = new ArrayList<>();
        List<Long> dailyCounts = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            LocalDate cur = d;
            dates.add(cur.format(MM_DD));
            dailyCounts.add(list.stream().filter(r -> r.getReserveTime() != null && r.getReserveTime().toLocalDate().equals(cur)).count());
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("kpis", Map.of(
                "total", total,
                "fulfillRate", fulfillRate,
                "cancelRate", cancelRate,
                "expireRate", expireRate
        ));
        res.put("statusDistribution", List.of(
                Map.of("name", "已确认", "value", confirmed),
                Map.of("name", "已履约", "value", used),
                Map.of("name", "已取消", "value", cancelled),
                Map.of("name", "已过期", "value", expired)
        ));
        res.put("dailyTrend", Map.of("dates", dates, "counts", dailyCounts));
        return res;
    }
}
