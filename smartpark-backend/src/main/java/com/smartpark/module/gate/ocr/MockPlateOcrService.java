package com.smartpark.module.gate.ocr;

import com.smartpark.common.exception.BizException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 零密钥本地演示 Mock OCR 实现：
 * 若文件名包含标准车牌号（如 京A88729.jpg）则直接提取，否则返回默认演示车牌 京A88729。
 */
@Service
@ConditionalOnProperty(prefix = "smartpark.ocr", name = "provider", havingValue = "mock", matchIfMissing = true)
public class MockPlateOcrService implements PlateOcrService {

    private static final Pattern PLATE_PATTERN =
            Pattern.compile("[京津沪渝冀豫云辽黑湘皖鲁新苏浙赣鄂桂甘晋蒙陕吉闽贵粤青藏川宁琼][A-Z][A-Z0-9]{5,6}");

    @Override
    public PlateOcrResult recognize(byte[] imageBytes, String filename) {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new BizException("上传图片不能为空");
        }
        String plate = "京A88729";
        if (StringUtils.hasText(filename)) {
            Matcher matcher = PLATE_PATTERN.matcher(filename.toUpperCase());
            if (matcher.find()) {
                plate = matcher.group();
            }
        }
        String color = plate.length() == 8 ? "GREEN" : "BLUE";
        double confidence = (filename != null && filename.toLowerCase().contains("lowconf")) ? 0.62 : 0.99;
        return PlateOcrResult.builder()
                .plateNumber(plate)
                .plateColor(color)
                .confidence(confidence)
                .provider(providerName())
                .build();
    }

    @Override
    public String providerName() {
        return "mock";
    }
}
