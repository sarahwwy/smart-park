package com.smartpark.module.auth.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("vehicle")
public class Vehicle {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String plateNumber;
    private String vehicleType;
    private String brandModel;
    private String plateColor;
    private Integer isDefault;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
