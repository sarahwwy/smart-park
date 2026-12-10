package com.smartpark.module.gate.controller;

import com.smartpark.common.api.Result;
import com.smartpark.common.exception.BizException;
import com.smartpark.module.gate.ocr.PlateOcrResult;
import com.smartpark.module.gate.ocr.PlateOcrService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/admin/gate")
@RequiredArgsConstructor
public class GateController {

    private final PlateOcrService plateOcrService;

    @PostMapping("/recognize")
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
}
