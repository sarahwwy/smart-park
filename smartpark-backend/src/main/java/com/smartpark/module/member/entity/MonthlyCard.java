package com.smartpark.module.member.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("monthlycard")
public class MonthlyCard {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long lotId;
    private String plateNumber;
    private String cardType;
    private BigDecimal price;
    private LocalDate startDate;
    private LocalDate endDate;
    private String status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
