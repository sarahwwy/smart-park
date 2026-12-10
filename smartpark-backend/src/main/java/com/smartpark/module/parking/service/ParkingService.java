package com.smartpark.module.parking.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpark.common.exception.BizException;
import com.smartpark.module.auth.entity.Vehicle;
import com.smartpark.module.auth.mapper.VehicleMapper;
import com.smartpark.module.gate.entity.ParkingRecord;
import com.smartpark.module.gate.mapper.ParkingRecordMapper;
import com.smartpark.module.parking.entity.ChargeRule;
import com.smartpark.module.parking.entity.ChargeRulePeriod;
import com.smartpark.module.parking.entity.ParkingLot;
import com.smartpark.module.parking.entity.ParkingSpace;
import com.smartpark.module.parking.mapper.ChargeRuleMapper;
import com.smartpark.module.parking.mapper.ChargeRulePeriodMapper;
import com.smartpark.module.parking.mapper.ParkingLotMapper;
import com.smartpark.module.parking.mapper.ParkingSpaceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ParkingService {

    private final ParkingLotMapper lotMapper;
    private final ParkingSpaceMapper spaceMapper;
    private final ChargeRuleMapper chargeRuleMapper;
    private final ChargeRulePeriodMapper chargeRulePeriodMapper;
    private final ParkingRecordMapper recordMapper;
    private final VehicleMapper vehicleMapper;

    public List<ParkingLot> listLots(String keyword, String status) {
        LambdaQueryWrapper<ParkingLot> qw = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like(ParkingLot::getName, keyword)
                    .or().like(ParkingLot::getAddress, keyword)
                    .or().like(ParkingLot::getPhone, keyword));
        }
        if (StringUtils.hasText(status)) {
            qw.eq(ParkingLot::getStatus, status);
        }
        qw.orderByAsc(ParkingLot::getId);
        return lotMapper.selectList(qw);
    }

    @Transactional(rollbackFor = Exception.class)
    public ParkingLot createLot(ParkingLot lot) {
        if (!StringUtils.hasText(lot.getName()) || !StringUtils.hasText(lot.getAddress())) {
            throw new BizException("停车场名称和地址不能为空");
        }
        if (lot.getLongitude() == null) lot.setLongitude(new BigDecimal("116.397428"));
        if (lot.getLatitude() == null) lot.setLatitude(new BigDecimal("39.909230"));
        if (lot.getTotalSpaces() == null) lot.setTotalSpaces(0);
        if (lot.getAvailableSpaces() == null) lot.setAvailableSpaces(0);
        if (!StringUtils.hasText(lot.getOpenHours())) lot.setOpenHours("24小时");
        if (!StringUtils.hasText(lot.getStatus())) lot.setStatus("OPEN");
        lotMapper.insert(lot);
        return lot;
    }

    @Transactional(rollbackFor = Exception.class)
    public ParkingLot updateLot(Long id, ParkingLot lot) {
        ParkingLot existing = lotMapper.selectById(id);
        if (existing == null) {
            throw new BizException(404, "停车场不存在");
        }
        lot.setId(id);
        lotMapper.updateById(lot);
        return lotMapper.selectById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteLot(Long id) {
        lotMapper.deleteById(id);
        spaceMapper.delete(new LambdaQueryWrapper<ParkingSpace>().eq(ParkingSpace::getLotId, id));
        chargeRuleMapper.delete(new LambdaQueryWrapper<ChargeRule>().eq(ChargeRule::getLotId, id));
    }

    public List<ParkingSpace> listSpaces(Long lotId, String floor, String status) {
        LambdaQueryWrapper<ParkingSpace> qw = new LambdaQueryWrapper<>();
        if (lotId != null) qw.eq(ParkingSpace::getLotId, lotId);
        if (StringUtils.hasText(floor)) qw.eq(ParkingSpace::getFloor, floor);
        if (StringUtils.hasText(status)) qw.eq(ParkingSpace::getStatus, status);
        qw.orderByAsc(ParkingSpace::getLotId, ParkingSpace::getFloor, ParkingSpace::getSpaceNo);
        return spaceMapper.selectList(qw);
    }

    @Transactional(rollbackFor = Exception.class)
    public ParkingSpace createSpace(ParkingSpace space) {
        if (space.getLotId() == null || !StringUtils.hasText(space.getSpaceNo())) {
            throw new BizException("所属停车场和车位编号不能为空");
        }
        if (!StringUtils.hasText(space.getFloor())) space.setFloor("1F");
        if (!StringUtils.hasText(space.getArea())) space.setArea("A");
        if (!StringUtils.hasText(space.getSpaceType())) space.setSpaceType("NORMAL");
        if (!StringUtils.hasText(space.getStatus())) space.setStatus("FREE");
        if (space.getPosX() == null) space.setPosX(20);
        if (space.getPosY() == null) space.setPosY(30);
        if (space.getIsShared() == null) space.setIsShared(0);
        space.setVersion(0);
        spaceMapper.insert(space);
        syncLotSpaceCounts(space.getLotId());
        return space;
    }

    @Transactional(rollbackFor = Exception.class)
    public ParkingSpace updateSpace(Long id, ParkingSpace space) {
        ParkingSpace existing = spaceMapper.selectById(id);
        if (existing == null) {
            throw new BizException(404, "车位不存在");
        }
        space.setId(id);
        space.setVersion(existing.getVersion());
        spaceMapper.updateById(space);
        syncLotSpaceCounts(existing.getLotId());
        return spaceMapper.selectById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteSpace(Long id) {
        ParkingSpace existing = spaceMapper.selectById(id);
        if (existing != null) {
            spaceMapper.deleteById(id);
            syncLotSpaceCounts(existing.getLotId());
        }
    }

    public void syncLotSpaceCounts(Long lotId) {
        ParkingLot lot = lotMapper.selectById(lotId);
        if (lot == null) return;
        long total = spaceMapper.selectCount(new LambdaQueryWrapper<ParkingSpace>().eq(ParkingSpace::getLotId, lotId));
        long free = spaceMapper.selectCount(new LambdaQueryWrapper<ParkingSpace>()
                .eq(ParkingSpace::getLotId, lotId)
                .eq(ParkingSpace::getStatus, "FREE"));
        lot.setTotalSpaces((int) total);
        lot.setAvailableSpaces((int) free);
        lotMapper.updateById(lot);
    }

    public Map<String, Object> getSpaceVisualization(Long lotId) {
        ParkingLot lot = lotMapper.selectById(lotId);
        if (lot == null) {
            throw new BizException(404, "停车场不存在");
        }
        List<ParkingSpace> spaces = listSpaces(lotId, null, null);
        Map<String, List<ParkingSpace>> byFloor = spaces.stream()
                .collect(Collectors.groupingBy(ParkingSpace::getFloor, LinkedHashMap::new, Collectors.toList()));

        long freeCount = spaces.stream().filter(s -> "FREE".equals(s.getStatus())).count();
        long occupiedCount = spaces.stream().filter(s -> "OCCUPIED".equals(s.getStatus())).count();
        long reservedCount = spaces.stream().filter(s -> "RESERVED".equals(s.getStatus())).count();
        long maintenanceCount = spaces.stream().filter(s -> "MAINTENANCE".equals(s.getStatus())).count();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("lot", lot);
        result.put("summary", Map.of(
                "total", spaces.size(),
                "free", freeCount,
                "occupied", occupiedCount,
                "reserved", reservedCount,
                "maintenance", maintenanceCount
        ));
        result.put("floors", byFloor);
        return result;
    }

    public List<ChargeRule> listChargeRules(Long lotId, String vehicleType, Integer enabled, String keyword) {
        LambdaQueryWrapper<ChargeRule> qw = new LambdaQueryWrapper<>();
        if (lotId != null) qw.eq(ChargeRule::getLotId, lotId);
        if (StringUtils.hasText(vehicleType)) qw.eq(ChargeRule::getVehicleType, vehicleType);
        if (enabled != null) qw.eq(ChargeRule::getEnabled, enabled);
        if (StringUtils.hasText(keyword)) qw.like(ChargeRule::getRuleName, keyword);
        qw.orderByDesc(ChargeRule::getId);
        return chargeRuleMapper.selectList(qw);
    }

    public ChargeRule findActiveRule(Long lotId, String vehicleType) {
        LocalDateTime now = LocalDateTime.now();
        String type = StringUtils.hasText(vehicleType) ? vehicleType : "SMALL";
        ChargeRule rule = chargeRuleMapper.selectOne(
                new LambdaQueryWrapper<ChargeRule>()
                        .eq(ChargeRule::getLotId, lotId)
                        .eq(ChargeRule::getVehicleType, type)
                        .eq(ChargeRule::getEnabled, 1)
                        .le(ChargeRule::getEffectiveTime, now)
                        .ge(ChargeRule::getExpireTime, now)
                        .orderByDesc(ChargeRule::getId)
                        .last("LIMIT 1")
        );
        if (rule == null) {
            rule = chargeRuleMapper.selectOne(
                    new LambdaQueryWrapper<ChargeRule>()
                            .eq(ChargeRule::getLotId, lotId)
                            .eq(ChargeRule::getEnabled, 1)
                            .orderByDesc(ChargeRule::getId)
                            .last("LIMIT 1")
            );
        }
        return rule;
    }

    public ChargeRule saveChargeRule(ChargeRule rule) {
        if (rule.getLotId() == null || !StringUtils.hasText(rule.getRuleName())) {
            throw new BizException("停车场和规则名称不能为空");
        }
        if (rule.getEffectiveTime() == null) rule.setEffectiveTime(LocalDateTime.now().minusDays(1));
        if (rule.getExpireTime() == null) rule.setExpireTime(LocalDateTime.now().plusYears(3));
        if (rule.getEnabled() == null) rule.setEnabled(1);
        if (rule.getId() == null) {
            chargeRuleMapper.insert(rule);
        } else {
            chargeRuleMapper.updateById(rule);
        }
        return rule;
    }

    public void deleteChargeRule(Long id) {
        chargeRuleMapper.deleteById(id);
        chargeRulePeriodMapper.delete(new LambdaQueryWrapper<ChargeRulePeriod>().eq(ChargeRulePeriod::getRuleId, id));
    }

    public List<ChargeRulePeriod> listRulePeriods(Long ruleId) {
        return chargeRulePeriodMapper.selectList(
                new LambdaQueryWrapper<ChargeRulePeriod>()
                        .eq(ChargeRulePeriod::getRuleId, ruleId)
                        .orderByAsc(ChargeRulePeriod::getSortOrder, ChargeRulePeriod::getId)
        );
    }

    @Transactional(rollbackFor = Exception.class)
    public List<ChargeRulePeriod> saveRulePeriods(Long ruleId, List<ChargeRulePeriod> periods) {
        chargeRulePeriodMapper.delete(new LambdaQueryWrapper<ChargeRulePeriod>().eq(ChargeRulePeriod::getRuleId, ruleId));
        if (periods != null) {
            int idx = 0;
            for (ChargeRulePeriod p : periods) {
                p.setId(null);
                p.setRuleId(ruleId);
                if (p.getSortOrder() == null) p.setSortOrder(idx++);
                chargeRulePeriodMapper.insert(p);
            }
        }
        return listRulePeriods(ruleId);
    }

    /**
     * 小程序端附近停车场：Haversine 距离排序 + 以生效 ChargeRule 为唯一单价来源。
     */
    public List<Map<String, Object>> nearbyLots(Double userLng, Double userLat, String keyword) {
        double lng = userLng != null ? userLng : 116.458564;
        double lat = userLat != null ? userLat : 39.909652;
        List<ParkingLot> lots = listLots(keyword, "OPEN");

        return lots.stream().map(lot -> {
            double distKm = haversineKm(lat, lng, lot.getLatitude().doubleValue(), lot.getLongitude().doubleValue());
            ChargeRule activeRule = findActiveRule(lot.getId(), "SMALL");
            BigDecimal hourlyPrice = activeRule != null ? activeRule.getFirstHourFee() : new BigDecimal("5.00");
            int freeMinutes = activeRule != null ? activeRule.getFreeMinutes() : 15;

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", lot.getId());
            item.put("name", lot.getName());
            item.put("address", lot.getAddress());
            item.put("longitude", lot.getLongitude());
            item.put("latitude", lot.getLatitude());
            item.put("totalSpaces", lot.getTotalSpaces());
            item.put("availableSpaces", lot.getAvailableSpaces());
            item.put("phone", lot.getPhone());
            item.put("openHours", lot.getOpenHours());
            item.put("status", lot.getStatus());
            item.put("hourlyPrice", hourlyPrice);
            item.put("freeMinutes", freeMinutes);
            item.put("distanceKm", BigDecimal.valueOf(distKm).setScale(2, RoundingMode.HALF_UP));
            return item;
        }).sorted(Comparator.comparing(m -> (BigDecimal) m.get("distanceKm"))).collect(Collectors.toList());
    }

    public Map<String, Object> getLotDetail(Long lotId) {
        ParkingLot lot = lotMapper.selectById(lotId);
        if (lot == null) {
            throw new BizException(404, "停车场不存在");
        }
        ChargeRule activeRule = findActiveRule(lotId, "SMALL");
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("lot", lot);
        detail.put("chargeRule", activeRule);
        detail.put("occupiedSpaces", Math.max(0, lot.getTotalSpaces() - lot.getAvailableSpaces()));
        return detail;
    }

    public Map<String, Object> getCurrentParking(Long userId) {
        List<Vehicle> vehicles = vehicleMapper.selectList(
                new LambdaQueryWrapper<Vehicle>().eq(Vehicle::getUserId, userId)
        );
        if (vehicles.isEmpty()) {
            return null;
        }
        List<String> plates = vehicles.stream().map(Vehicle::getPlateNumber).toList();
        ParkingRecord record = recordMapper.selectOne(
                new LambdaQueryWrapper<ParkingRecord>()
                        .in(ParkingRecord::getPlateNumber, plates)
                        .eq(ParkingRecord::getStatus, "PARKING")
                        .orderByDesc(ParkingRecord::getEntryTime)
                        .last("LIMIT 1")
        );
        if (record == null) {
            return null;
        }
        ParkingLot lot = lotMapper.selectById(record.getLotId());
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("recordId", record.getId());
        res.put("plateNumber", record.getPlateNumber());
        res.put("lotId", record.getLotId());
        res.put("lotName", lot != null ? lot.getName() : "");
        res.put("entryTime", record.getEntryTime());
        return res;
    }

    public Map<String, Object> findCar(Long userId) {
        Map<String, Object> current = getCurrentParking(userId);
        if (current == null) {
            return null;
        }
        ParkingRecord record = recordMapper.selectById((Long) current.get("recordId"));
        ParkingSpace space = record != null && record.getSpaceId() != null
                ? spaceMapper.selectById(record.getSpaceId())
                : null;
        List<ParkingSpace> floorSpaces = space != null
                ? listSpaces(space.getLotId(), space.getFloor(), null)
                : List.of();

        Map<String, Object> res = new LinkedHashMap<>(current);
        res.put("spaceId", space != null ? space.getId() : null);
        res.put("floor", space != null ? space.getFloor() : "1F");
        res.put("area", space != null ? space.getArea() : "A");
        res.put("spaceNo", space != null ? space.getSpaceNo() : "自动分配");
        res.put("posX", space != null && space.getPosX() != null ? space.getPosX() : 50);
        res.put("posY", space != null && space.getPosY() != null ? space.getPosY() : 50);
        res.put("floorSpaces", floorSpaces);
        return res;
    }

    private double haversineKm(double lat1, double lng1, double lat2, double lng2) {
        double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * r * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
