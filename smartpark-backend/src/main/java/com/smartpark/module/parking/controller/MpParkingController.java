package com.smartpark.module.parking.controller;

import com.smartpark.common.api.Result;
import com.smartpark.module.parking.service.ParkingService;
import com.smartpark.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/mp")
@RequiredArgsConstructor
public class MpParkingController {

    private final ParkingService parkingService;

    @GetMapping("/lots/nearby")
    public Result<List<Map<String, Object>>> nearbyLots(
            @RequestParam(required = false) Double lng,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) String keyword) {
        return Result.ok(parkingService.nearbyLots(lng, lat, keyword));
    }

    @GetMapping("/lots/{lotId}")
    public Result<Map<String, Object>> lotDetail(@PathVariable Long lotId) {
        return Result.ok(parkingService.getLotDetail(lotId));
    }

    @GetMapping("/lots/{lotId}/spaces/map")
    public Result<Map<String, Object>> spaceMap(@PathVariable Long lotId) {
        return Result.ok(parkingService.getSpaceVisualization(lotId));
    }

    @GetMapping("/parking/current")
    public Result<Map<String, Object>> currentParking() {
        return Result.ok(parkingService.getCurrentParking(UserContext.getUserId()));
    }

    @GetMapping("/parking/find-car")
    public Result<Map<String, Object>> findCar() {
        return Result.ok(parkingService.findCar(UserContext.getUserId()));
    }
}
