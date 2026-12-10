package com.smartpark.module.gate.ocr;

/**
 * 车牌 OCR 识别统一策略接口（支持百度智能云 / 阿里云 / 本地 Mock 自由切换）。
 */
public interface PlateOcrService {

    /**
     * 识别上传图片中的车牌信息。
     *
     * @param imageBytes 图片字节流 (jpg/png)
     * @param filename   原始文件名（Mock 模式可用于辅助识别）
     * @return 车牌识别结果
     */
    PlateOcrResult recognize(byte[] imageBytes, String filename);

    String providerName();
}
