package com.smartpark.module.billing.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("parkingorder")
public class ParkingOrder {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private Long recordId;
    private Long userId;
    private Long lotId;
    private String plateNumber;
    private Long durationMinutes;
    private BigDecimal originalAmount;
    private BigDecimal discountAmount;
    private BigDecimal payAmount;
    private Long userCouponId;
    private Integer isMonthlyFree;
    private String status;
    private LocalDateTime payTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
