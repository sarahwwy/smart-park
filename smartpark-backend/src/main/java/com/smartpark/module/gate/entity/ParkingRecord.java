package com.smartpark.module.gate.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("parkingrecord")
public class ParkingRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long lotId;
    private Long spaceId;
    private Long vehicleId;
    private String plateNumber;
    private LocalDateTime entryTime;
    private LocalDateTime exitTime;
    private String entryImage;
    private String exitImage;
    private Long durationMinutes;
    private String status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
