package com.smartpark.module.sharing.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("shared_space_listing")
public class SharedSpaceListing {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long ownerUserId;
    private Long lotId;
    private Long spaceId;
    private LocalDateTime shareStart;
    private LocalDateTime shareEnd;
    private BigDecimal hourlyPrice;
    private BigDecimal ownerRatio;
    private String auditStatus;
    private String status;
    private LocalDateTime createTime;
}
