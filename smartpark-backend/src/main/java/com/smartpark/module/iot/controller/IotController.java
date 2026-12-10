package com.smartpark.module.iot.controller;

import com.smartpark.common.api.Result;
import com.smartpark.module.iot.entity.DevWarningLog;
import com.smartpark.module.iot.entity.IotDevice;
import com.smartpark.module.iot.service.IotService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/iot")
@RequiredArgsConstructor
public class IotController {

    private final IotService iotService;

    @GetMapping("/devices")
    public Result<List<IotDevice>> listDevices(
            @RequestParam(required = false) Long lotId,
            @RequestParam(required = false) String deviceType) {
        return Result.ok(iotService.listDevices(lotId, deviceType));
    }

    @PostMapping("/devices")
    public Result<IotDevice> createDevice(@RequestBody IotDevice device) {
        return Result.ok(iotService.createDevice(device));
    }

    @DeleteMapping("/devices/{id}")
    public Result<Void> deleteDevice(@PathVariable Long id) {
        iotService.deleteDevice(id);
        return Result.ok();
    }

    @PostMapping("/sensor-event")
    public Result<Map<String, Object>> sensorEvent(@RequestBody SensorEventReq req) {
        return Result.ok(iotService.handleSensorEvent(req.getDeviceCode(), req.getEventType(), req.getDetail()));
    }

    @GetMapping("/warnings")
    public Result<List<DevWarningLog>> listWarnings(@RequestParam(required = false) String status) {
        return Result.ok(iotService.listWarnings(status));
    }

    @PutMapping("/warnings/{id}/resolve")
    public Result<DevWarningLog> resolveWarning(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        return Result.ok(iotService.resolveWarning(id, body != null ? body.get("remark") : null));
    }

    @Data
    public static class SensorEventReq {
        private String deviceCode;
        private String eventType;
        private String detail;
    }
}
