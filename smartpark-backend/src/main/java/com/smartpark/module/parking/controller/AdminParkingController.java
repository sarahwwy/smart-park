package com.smartpark.module.parking.controller;

import com.smartpark.common.api.Result;
import com.smartpark.module.parking.entity.ChargeRule;
import com.smartpark.module.parking.entity.ParkingLot;
import com.smartpark.module.parking.entity.ParkingSpace;
import com.smartpark.module.parking.service.ParkingService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminParkingController {

    private final ParkingService parkingService;

    @GetMapping("/lots")
    public Result<List<ParkingLot>> listLots(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        return Result.ok(parkingService.listLots(keyword, status));
    }

    @PostMapping("/lots")
    public Result<ParkingLot> createLot(@RequestBody ParkingLot lot) {
        return Result.ok(parkingService.createLot(lot));
    }

    @PutMapping("/lots/{id}")
    public Result<ParkingLot> updateLot(@PathVariable Long id, @RequestBody ParkingLot lot) {
        return Result.ok(parkingService.updateLot(id, lot));
    }

    @DeleteMapping("/lots/{id}")
    public Result<Void> deleteLot(@PathVariable Long id) {
        parkingService.deleteLot(id);
        return Result.ok();
    }

    @GetMapping("/spaces")
    public Result<List<ParkingSpace>> listSpaces(
            @RequestParam(required = false) Long lotId,
            @RequestParam(required = false) String floor,
            @RequestParam(required = false) String status) {
        return Result.ok(parkingService.listSpaces(lotId, floor, status));
    }

    @PostMapping("/spaces")
    public Result<ParkingSpace> createSpace(@RequestBody ParkingSpace space) {
        return Result.ok(parkingService.createSpace(space));
    }

    @PutMapping("/spaces/{id}")
    public Result<ParkingSpace> updateSpace(@PathVariable Long id, @RequestBody ParkingSpace space) {
        return Result.ok(parkingService.updateSpace(id, space));
    }

    @DeleteMapping("/spaces/{id}")
    public Result<Void> deleteSpace(@PathVariable Long id) {
        parkingService.deleteSpace(id);
        return Result.ok();
    }

    @GetMapping("/lots/{lotId}/spaces/map")
    public Result<Map<String, Object>> spaceMap(@PathVariable Long lotId) {
        return Result.ok(parkingService.getSpaceVisualization(lotId));
    }

    @GetMapping("/charge-rules")
    public Result<List<ChargeRule>> listRules(
            @RequestParam(required = false) Long lotId,
            @RequestParam(required = false) String vehicleType,
            @RequestParam(required = false) Integer enabled,
            @RequestParam(required = false) String keyword) {
        return Result.ok(parkingService.listChargeRules(lotId, vehicleType, enabled, keyword));
    }

    @PostMapping("/charge-rules")
    public Result<ChargeRule> createRule(@RequestBody ChargeRule rule) {
        rule.setId(null);
        return Result.ok(parkingService.saveChargeRule(rule));
    }

    @PutMapping("/charge-rules/{id}")
    public Result<ChargeRule> updateRule(@PathVariable Long id, @RequestBody ChargeRule rule) {
        rule.setId(id);
        return Result.ok(parkingService.saveChargeRule(rule));
    }

    @DeleteMapping("/charge-rules/{id}")
    public Result<Void> deleteRule(@PathVariable Long id) {
        parkingService.deleteChargeRule(id);
        return Result.ok();
    }

    @GetMapping("/charge-rules/{ruleId}/periods")
    public Result<List<com.smartpark.module.parking.entity.ChargeRulePeriod>> listRulePeriods(@PathVariable Long ruleId) {
        return Result.ok(parkingService.listRulePeriods(ruleId));
    }

    @PutMapping("/charge-rules/{ruleId}/periods")
    public Result<List<com.smartpark.module.parking.entity.ChargeRulePeriod>> saveRulePeriods(
            @PathVariable Long ruleId,
            @RequestBody List<com.smartpark.module.parking.entity.ChargeRulePeriod> periods) {
        return Result.ok(parkingService.saveRulePeriods(ruleId, periods));
    }
}
