package com.smartpark.module.parking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("parkinglot")
public class ParkingLot {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String address;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private Integer totalSpaces;
    private Integer availableSpaces;
    private String coverImage;
    private String phone;
    private String openHours;
    private String status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
