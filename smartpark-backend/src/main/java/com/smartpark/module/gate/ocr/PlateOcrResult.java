package com.smartpark.module.gate.ocr;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlateOcrResult {
    private String plateNumber;
    private String plateColor;
    private double confidence;
    private String provider;
}
