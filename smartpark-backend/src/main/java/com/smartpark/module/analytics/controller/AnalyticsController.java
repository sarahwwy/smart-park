package com.smartpark.module.analytics.controller;

import com.smartpark.common.api.Result;
import com.smartpark.module.analytics.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        return Result.ok(analyticsService.overview());
    }

    @GetMapping("/orders")
    public Result<Map<String, Object>> orders(
            @RequestParam(required = false) Long lotId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return Result.ok(analyticsService.orderAnalytics(lotId, startDate, endDate));
    }

    @GetMapping("/records")
    public Result<Map<String, Object>> records(
            @RequestParam(required = false) Long lotId,
            @RequestParam(defaultValue = "7") int days) {
        return Result.ok(analyticsService.recordAnalytics(lotId, days));
    }

    @GetMapping("/reservations")
    public Result<Map<String, Object>> reservations(
            @RequestParam(required = false) Long lotId,
            @RequestParam(defaultValue = "7") int days) {
        return Result.ok(analyticsService.reservationAnalytics(lotId, days));
    }
}
