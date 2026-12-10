package com.smartpark.module.iot.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpark.common.exception.BizException;
import com.smartpark.module.iot.entity.DevWarningLog;
import com.smartpark.module.iot.entity.IotDevice;
import com.smartpark.module.iot.mapper.DevWarningLogMapper;
import com.smartpark.module.iot.mapper.IotDeviceMapper;
import com.smartpark.module.parking.entity.ParkingSpace;
import com.smartpark.module.parking.mapper.ParkingSpaceMapper;
import com.smartpark.module.parking.service.ParkingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class IotService {

    private final IotDeviceMapper deviceMapper;
    private final DevWarningLogMapper warningMapper;
    private final ParkingSpaceMapper spaceMapper;
    private final ParkingService parkingService;

    public List<IotDevice> listDevices(Long lotId, String deviceType) {
        LambdaQueryWrapper<IotDevice> qw = new LambdaQueryWrapper<>();
        if (lotId != null) qw.eq(IotDevice::getLotId, lotId);
        if (StringUtils.hasText(deviceType)) qw.eq(IotDevice::getDeviceType, deviceType);
        qw.orderByDesc(IotDevice::getId);
        return deviceMapper.selectList(qw);
    }

    public IotDevice createDevice(IotDevice device) {
        if (device.getLotId() == null || !StringUtils.hasText(device.getDeviceCode()) || !StringUtils.hasText(device.getDeviceName())) {
            throw new BizException("停车场、设备编码和设备名称不能为空");
        }
        if (!StringUtils.hasText(device.getDeviceType())) device.setDeviceType("GEOMAGNETIC");
        if (!StringUtils.hasText(device.getOnlineStatus())) device.setOnlineStatus("ONLINE");
        device.setLastHeartbeat(LocalDateTime.now());
        deviceMapper.insert(device);
        return device;
    }

    public void deleteDevice(Long id) {
        deviceMapper.deleteById(id);
    }

    /**
     * 模拟地磁/道闸/充电桩物联网事件上报：
     * - OCCUPIED / FREE：联动更新绑定车位状态与场站余位；
     * - FAULT：标记设备故障并自动创建运维告警工单。
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> handleSensorEvent(String deviceCode, String eventType, String detail) {
        IotDevice device = deviceMapper.selectOne(
                new LambdaQueryWrapper<IotDevice>().eq(IotDevice::getDeviceCode, deviceCode)
        );
        if (device == null) {
            throw new BizException(404, "未找到设备编码: " + deviceCode);
        }
        device.setLastHeartbeat(LocalDateTime.now());
        String evt = eventType != null ? eventType.trim().toUpperCase() : "HEARTBEAT";

        DevWarningLog createdWarning = null;
        if ("FAULT".equals(evt)) {
            device.setOnlineStatus("FAULT");
            createdWarning = new DevWarningLog();
            createdWarning.setDeviceId(device.getId());
            createdWarning.setLotId(device.getLotId());
            createdWarning.setWarningType("SENSOR_FAULT");
            createdWarning.setWarningMsg(StringUtils.hasText(detail) ? detail : device.getDeviceName() + " 上报硬件异常");
            createdWarning.setStatus("OPEN");
            warningMapper.insert(createdWarning);
        } else {
            device.setOnlineStatus("ONLINE");
            if (device.getSpaceId() != null && ("OCCUPIED".equals(evt) || "FREE".equals(evt))) {
                ParkingSpace space = spaceMapper.selectById(device.getSpaceId());
                if (space != null) {
                    space.setStatus(evt);
                    spaceMapper.updateById(space);
                    parkingService.syncLotSpaceCounts(device.getLotId());
                }
            }
        }
        deviceMapper.updateById(device);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("device", device);
        res.put("eventType", evt);
        res.put("warning", createdWarning);
        return res;
    }

    public List<DevWarningLog> listWarnings(String status) {
        LambdaQueryWrapper<DevWarningLog> qw = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) qw.eq(DevWarningLog::getStatus, status);
        qw.orderByDesc(DevWarningLog::getId);
        return warningMapper.selectList(qw);
    }

    @Transactional(rollbackFor = Exception.class)
    public DevWarningLog resolveWarning(Long warningId, String remark) {
        DevWarningLog log = warningMapper.selectById(warningId);
        if (log == null) {
            throw new BizException(404, "告警工单不存在");
        }
        log.setStatus("RESOLVED");
        log.setHandleRemark(StringUtils.hasText(remark) ? remark.trim() : "已现场排查恢复");
        log.setResolveTime(LocalDateTime.now());
        warningMapper.updateById(log);

        IotDevice device = deviceMapper.selectById(log.getDeviceId());
        if (device != null && "FAULT".equals(device.getOnlineStatus())) {
            device.setOnlineStatus("ONLINE");
            deviceMapper.updateById(device);
        }
        return log;
    }
}
