package com.smartpark.module.gate.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("plate_audit_record")
public class PlateAuditRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long lotId;
    private String rawPlate;
    private String correctedPlate;
    private BigDecimal confidence;
    private String captureImage;
    private String direction;
    private String reason;
    private String status;
    private Long operatorId;
    private LocalDateTime createTime;
    private LocalDateTime handleTime;
}
