package com.smartpark.module.billing.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("refund_audit")
public class RefundAudit {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private String orderNo;
    private Long userId;
    private BigDecimal refundAmount;
    private String refundChannel;
    private String reason;
    private Long operatorId;
    private String status;
    private LocalDateTime createTime;
}
