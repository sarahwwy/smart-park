package com.smartpark.module.iot.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("iot_device")
public class IotDevice {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long lotId;
    private Long spaceId;
    private String deviceCode;
    private String deviceName;
    private String deviceType;
    private String onlineStatus;
    private LocalDateTime lastHeartbeat;
    private LocalDateTime createTime;
}
