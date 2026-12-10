package com.smartpark.module.parking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@TableName("chargerule_period")
public class ChargeRulePeriod {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long ruleId;
    private String periodName;
    private LocalTime startTime;
    private LocalTime endTime;
    private BigDecimal hourlyFee;
    private Integer sortOrder;
    private LocalDateTime createTime;
}
