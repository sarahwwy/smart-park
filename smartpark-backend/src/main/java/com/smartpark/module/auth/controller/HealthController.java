package com.smartpark.module.auth.controller;

import com.smartpark.common.api.Result;
import com.smartpark.module.gate.ocr.PlateOcrService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class HealthController {

    private final PlateOcrService plateOcrService;

    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        return Result.ok(Map.of(
                "service", "smartpark-backend",
                "status", "UP",
                "ocrProvider", plateOcrService.providerName(),
                "timestamp", LocalDateTime.now().toString()
        ));
    }
}
