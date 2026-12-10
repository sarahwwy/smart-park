package com.smartpark.module.gate.ocr;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartpark.common.exception.BizException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.Base64;
import java.util.Map;

/**
 * 阿里云云市场车牌识别 API 实现（APPCODE 鉴权模式）。
 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "smartpark.ocr", name = "provider", havingValue = "aliyun")
public class AliyunPlateOcrService implements PlateOcrService {

    private final String appCode;
    private final String endpoint;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public AliyunPlateOcrService(
            @Value("${smartpark.ocr.aliyun.app-code:}") String appCode,
            @Value("${smartpark.ocr.aliyun.endpoint}") String endpoint,
            ObjectMapper objectMapper) {
        this.appCode = appCode;
        this.endpoint = endpoint;
        this.restClient = RestClient.create();
        this.objectMapper = objectMapper;
    }

    @Override
    public PlateOcrResult recognize(byte[] imageBytes, String filename) {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new BizException("上传图片不能为空");
        }
        if (!StringUtils.hasText(appCode)) {
            throw new BizException("未配置阿里云 OCR APPCODE");
        }
        Map<String, Object> payload = Map.of(
                "image", Base64.getEncoder().encodeToString(imageBytes),
                "configure", Map.of("multi_crop", false)
        );
        String responseBody = restClient.post()
                .uri(endpoint)
                .header("Authorization", "APPCODE " + appCode)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(String.class);

        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode plates = root.path("plates");
            String plateNumber = plates.isArray() && !plates.isEmpty()
                    ? plates.get(0).path("txt").asText()
                    : root.path("number").asText();
            if (!StringUtils.hasText(plateNumber)) {
                throw new BizException("阿里云 OCR 未识别到有效车牌");
            }
            String color = plates.isArray() && !plates.isEmpty()
                    ? plates.get(0).path("cls_name").asText("BLUE").toUpperCase()
                    : "BLUE";
            return PlateOcrResult.builder()
                    .plateNumber(plateNumber)
                    .plateColor(color)
                    .confidence(0.97)
                    .provider(providerName())
                    .build();
        } catch (BizException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Parse Aliyun OCR response failed", ex);
            throw new BizException("解析阿里云车牌识别响应失败");
        }
    }

    @Override
    public String providerName() {
        return "aliyun";
    }
}
