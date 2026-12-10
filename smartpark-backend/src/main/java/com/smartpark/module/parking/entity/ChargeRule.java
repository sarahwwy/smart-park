package com.smartpark.module.parking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("chargerule")
public class ChargeRule {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long lotId;
    private String ruleName;
    private String vehicleType;
    private Integer freeMinutes;
    private BigDecimal firstHourFee;
    private BigDecimal extraHourFee;
    private BigDecimal dailyCap;
    private LocalDateTime effectiveTime;
    private LocalDateTime expireTime;
    private Integer enabled;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
