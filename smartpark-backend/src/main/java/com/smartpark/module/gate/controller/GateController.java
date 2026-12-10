package com.smartpark.module.gate.controller;

import com.smartpark.common.api.Result;
import com.smartpark.common.exception.BizException;
import com.smartpark.module.gate.entity.ParkingRecord;
import com.smartpark.module.gate.ocr.PlateOcrResult;
import com.smartpark.module.gate.ocr.PlateOcrService;
import com.smartpark.module.gate.service.GateService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class GateController {

    private final PlateOcrService plateOcrService;
    private final GateService gateService;

    @PostMapping("/gate/recognize")
    public Result<PlateOcrResult> recognize(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException("请先上传车辆抓拍图片");
        }
        try {
            return Result.ok(plateOcrService.recognize(file.getBytes(), file.getOriginalFilename()));
        } catch (IOException ex) {
            throw new BizException("读取上传图片失败");
        }
    }

    @PostMapping("/gate/recognize-and-process")
    public Result<Map<String, Object>> recognizeAndProcess(
            @RequestParam("lotId") Long lotId,
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "manualPlate", required = false) String manualPlate) {
        return Result.ok(gateService.recognizeAndProcess(lotId, file, manualPlate));
    }

    @GetMapping("/records")
    public Result<List<ParkingRecord>> listRecords(
            @RequestParam(required = false) Long lotId,
            @RequestParam(required = false) String plateNumber,
            @RequestParam(required = false) String status) {
        return Result.ok(gateService.listRecords(lotId, plateNumber, status));
    }

    @GetMapping("/gate/audits")
    public Result<List<com.smartpark.module.gate.entity.PlateAuditRecord>> listAudits(
            @RequestParam(required = false) String status) {
        return Result.ok(gateService.listAudits(status));
    }

    @PostMapping("/gate/audits/{id}/approve")
    public Result<Map<String, Object>> approveAudit(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body) {
        String corrected = body != null ? body.get("correctedPlate") : null;
        return Result.ok(gateService.approveAudit(com.smartpark.security.UserContext.getUserId(), id, corrected));
    }
}
