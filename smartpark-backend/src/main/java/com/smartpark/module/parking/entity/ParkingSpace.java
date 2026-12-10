package com.smartpark.module.parking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("parkingspace")
public class ParkingSpace {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long lotId;
    private String floor;
    private String area;
    private String spaceNo;
    private String spaceType;
    private String status;
    private Integer posX;
    private Integer posY;
    private Integer isShared;
    private Long ownerUserId;
    @Version
    private Integer version;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
