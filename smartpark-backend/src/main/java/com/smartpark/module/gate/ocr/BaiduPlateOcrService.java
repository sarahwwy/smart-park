package com.smartpark.module.gate.ocr;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartpark.common.exception.BizException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.Base64;

/**
 * 百度智能云车牌识别 API 实现（文档: https://ai.baidu.com/ai-doc/OCR/ck3h7y191）。
 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "smartpark.ocr", name = "provider", havingValue = "baidu")
public class BaiduPlateOcrService implements PlateOcrService {

    private static final String TOKEN_URL = "https://aip.baidubce.com/oauth/2.0/token";
    private static final String OCR_URL = "https://aip.baidubce.com/rest/2.0/ocr/v1/license_plate";

    private final String apiKey;
    private final String secretKey;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    private volatile String cachedAccessToken;
    private volatile Instant tokenExpireAt = Instant.EPOCH;

    public BaiduPlateOcrService(
            @Value("${smartpark.ocr.baidu.api-key:}") String apiKey,
            @Value("${smartpark.ocr.baidu.secret-key:}") String secretKey,
            ObjectMapper objectMapper) {
        this.apiKey = apiKey;
        this.secretKey = secretKey;
        this.restClient = RestClient.create();
        this.objectMapper = objectMapper;
    }

    @Override
    public PlateOcrResult recognize(byte[] imageBytes, String filename) {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new BizException("上传图片不能为空");
        }
        String accessToken = getAccessToken();
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("image", Base64.getEncoder().encodeToString(imageBytes));

        String responseBody = restClient.post()
                .uri(OCR_URL + "?access_token=" + accessToken)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(String.class);

        try {
            JsonNode root = objectMapper.readTree(responseBody);
            if (root.has("error_code")) {
                throw new BizException("百度车牌识别失败: " + root.path("error_msg").asText());
            }
            JsonNode wordsResult = root.path("words_result");
            String plateNumber = wordsResult.path("number").asText();
            if (!StringUtils.hasText(plateNumber)) {
                throw new BizException("未检测到有效车牌号");
            }
            String color = wordsResult.path("color").asText("blue").toUpperCase();
            return PlateOcrResult.builder()
                    .plateNumber(plateNumber)
                    .plateColor(color)
                    .confidence(0.98)
                    .provider(providerName())
                    .build();
        } catch (BizException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Parse Baidu OCR response failed", ex);
            throw new BizException("解析百度车牌识别响应失败");
        }
    }

    private synchronized String getAccessToken() {
        if (cachedAccessToken != null && Instant.now().isBefore(tokenExpireAt)) {
            return cachedAccessToken;
        }
        if (!StringUtils.hasText(apiKey) || !StringUtils.hasText(secretKey)) {
            throw new BizException("未配置百度 OCR API Key / Secret Key");
        }
        String url = TOKEN_URL + "?grant_type=client_credentials&client_id=" + apiKey + "&client_secret=" + secretKey;
        String resp = restClient.post().uri(url).retrieve().body(String.class);
        try {
            JsonNode node = objectMapper.readTree(resp);
            String token = node.path("access_token").asText();
            long expiresIn = node.path("expires_in").asLong(2592000L);
            if (!StringUtils.hasText(token)) {
                throw new BizException("获取百度 OCR AccessToken 失败");
            }
            cachedAccessToken = token;
            tokenExpireAt = Instant.now().plusSeconds(Math.max(60, expiresIn - 300));
            return cachedAccessToken;
        } catch (BizException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Fetch Baidu OCR token failed", ex);
            throw new BizException("请求百度 OCR Token 异常");
        }
    }

    @Override
    public String providerName() {
        return "baidu";
    }
}
