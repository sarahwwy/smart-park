package com.smartpark.module.iot.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("dev_warning_log")
public class DevWarningLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long deviceId;
    private Long lotId;
    private String warningType;
    private String warningMsg;
    private String status;
    private String handleRemark;
    private LocalDateTime createTime;
    private LocalDateTime resolveTime;
}
