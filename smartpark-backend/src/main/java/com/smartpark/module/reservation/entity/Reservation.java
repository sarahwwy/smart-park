package com.smartpark.module.reservation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("reservation")
public class Reservation {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long vehicleId;
    private String plateNumber;
    private Long lotId;
    private Long spaceId;
    private LocalDateTime reserveTime;
    private LocalDateTime arriveTime;
    private LocalDateTime expireTime;
    private Integer reminded;
    private String status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
