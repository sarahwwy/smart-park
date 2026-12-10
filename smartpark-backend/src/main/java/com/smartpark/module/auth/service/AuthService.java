package com.smartpark.module.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpark.common.exception.BizException;
import com.smartpark.module.auth.entity.AppUser;
import com.smartpark.module.auth.entity.Vehicle;
import com.smartpark.module.auth.mapper.AppUserMapper;
import com.smartpark.module.auth.mapper.VehicleMapper;
import com.smartpark.module.billing.entity.ParkingOrder;
import com.smartpark.module.billing.mapper.ParkingOrderMapper;
import com.smartpark.module.member.entity.UserCoupon;
import com.smartpark.module.member.mapper.UserCouponMapper;
import com.smartpark.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AppUserMapper appUserMapper;
    private final VehicleMapper vehicleMapper;
    private final UserCouponMapper userCouponMapper;
    private final ParkingOrderMapper parkingOrderMapper;
    private final JwtTokenProvider jwtTokenProvider;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public Map<String, Object> login(String username, String password) {
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            throw new BizException("用户名和密码不能为空");
        }
        AppUser user = appUserMapper.selectOne(
                new LambdaQueryWrapper<AppUser>().eq(AppUser::getUsername, username.trim())
        );
        if (user == null) {
            throw new BizException(401, "账号或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException(403, "账号已被禁用");
        }
        boolean matched = user.getPassword().startsWith("$2")
                ? passwordEncoder.matches(password, user.getPassword())
                : password.equals(user.getPassword());
        if (!matched) {
            throw new BizException(401, "账号或密码错误");
        }
        String token = jwtTokenProvider.createToken(user.getId(), user.getUsername(), user.getRole());
        Map<String, Object> resp = new HashMap<>();
        resp.put("token", token);
        resp.put("user", user);
        return resp;
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> register(String username, String password, String nickname, String phone) {
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            throw new BizException("用户名和密码不能为空");
        }
        Long exists = appUserMapper.selectCount(
                new LambdaQueryWrapper<AppUser>().eq(AppUser::getUsername, username.trim())
        );
        if (exists > 0) {
            throw new BizException("用户名已存在");
        }
        AppUser user = new AppUser();
        user.setUsername(username.trim());
        user.setPassword(passwordEncoder.encode(password));
        user.setNickname(StringUtils.hasText(nickname) ? nickname.trim() : username.trim());
        user.setPhone(phone);
        user.setRole("USER");
        user.setBalance(BigDecimal.ZERO);
        user.setStatus(1);
        appUserMapper.insert(user);

        String token = jwtTokenProvider.createToken(user.getId(), user.getUsername(), user.getRole());
        Map<String, Object> resp = new HashMap<>();
        resp.put("token", token);
        resp.put("user", user);
        return resp;
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> wxLogin(String code) {
        if (!StringUtils.hasText(code)) {
            throw new BizException("微信登录 code 不能为空");
        }
        String mockOpenId = "wx_demo_" + code.trim();
        AppUser user = appUserMapper.selectOne(
                new LambdaQueryWrapper<AppUser>().eq(AppUser::getOpenid, mockOpenId)
        );
        if (user == null) {
            user = new AppUser();
            user.setUsername("wx_" + Math.abs(mockOpenId.hashCode()));
            user.setPassword(passwordEncoder.encode("wx123456"));
            user.setNickname("微信车主");
            user.setOpenid(mockOpenId);
            user.setRole("USER");
            user.setBalance(BigDecimal.ZERO);
            user.setStatus(1);
            appUserMapper.insert(user);
        }
        String token = jwtTokenProvider.createToken(user.getId(), user.getUsername(), user.getRole());
        Map<String, Object> resp = new HashMap<>();
        resp.put("token", token);
        resp.put("user", user);
        return resp;
    }

    public Map<String, Object> getProfile(Long userId) {
        AppUser user = appUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        long unusedCoupons = userCouponMapper.selectCount(
                new LambdaQueryWrapper<UserCoupon>()
                        .eq(UserCoupon::getUserId, userId)
                        .eq(UserCoupon::getStatus, "UNUSED")
        );
        long orderCount = parkingOrderMapper.selectCount(
                new LambdaQueryWrapper<ParkingOrder>().eq(ParkingOrder::getUserId, userId)
        );
        List<Vehicle> vehicles = vehicleMapper.selectList(
                new LambdaQueryWrapper<Vehicle>()
                        .eq(Vehicle::getUserId, userId)
                        .orderByDesc(Vehicle::getIsDefault)
                        .orderByDesc(Vehicle::getId)
        );
        Map<String, Object> profile = new HashMap<>();
        profile.put("user", user);
        profile.put("unusedCouponCount", unusedCoupons);
        profile.put("orderCount", orderCount);
        profile.put("vehicles", vehicles);
        return profile;
    }

    @Transactional(rollbackFor = Exception.class)
    public Vehicle addVehicle(Long userId, Vehicle vehicle) {
        if (!StringUtils.hasText(vehicle.getPlateNumber())) {
            throw new BizException("车牌号不能为空");
        }
        String plate = vehicle.getPlateNumber().trim().toUpperCase();
        Long exists = vehicleMapper.selectCount(
                new LambdaQueryWrapper<Vehicle>().eq(Vehicle::getPlateNumber, plate)
        );
        if (exists > 0) {
            throw new BizException("该车牌号已被绑定");
        }
        vehicle.setUserId(userId);
        vehicle.setPlateNumber(plate);
        if (!StringUtils.hasText(vehicle.getVehicleType())) {
            vehicle.setVehicleType("SMALL");
        }
        if (!StringUtils.hasText(vehicle.getPlateColor())) {
            vehicle.setPlateColor(plate.length() == 8 ? "GREEN" : "BLUE");
        }
        Long userVehicleCount = vehicleMapper.selectCount(
                new LambdaQueryWrapper<Vehicle>().eq(Vehicle::getUserId, userId)
        );
        if (userVehicleCount == 0 || Integer.valueOf(1).equals(vehicle.getIsDefault())) {
            clearDefaultVehicle(userId);
            vehicle.setIsDefault(1);
        } else {
            vehicle.setIsDefault(0);
        }
        vehicleMapper.insert(vehicle);
        return vehicle;
    }

    @Transactional(rollbackFor = Exception.class)
    public void setDefaultVehicle(Long userId, Long vehicleId) {
        Vehicle target = vehicleMapper.selectById(vehicleId);
        if (target == null || !target.getUserId().equals(userId)) {
            throw new BizException(404, "车辆不存在");
        }
        clearDefaultVehicle(userId);
        target.setIsDefault(1);
        vehicleMapper.updateById(target);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteVehicle(Long userId, Long vehicleId) {
        Vehicle target = vehicleMapper.selectById(vehicleId);
        if (target == null || !target.getUserId().equals(userId)) {
            throw new BizException(404, "车辆不存在");
        }
        vehicleMapper.deleteById(vehicleId);
    }

    private void clearDefaultVehicle(Long userId) {
        List<Vehicle> list = vehicleMapper.selectList(
                new LambdaQueryWrapper<Vehicle>()
                        .eq(Vehicle::getUserId, userId)
                        .eq(Vehicle::getIsDefault, 1)
        );
        for (Vehicle v : list) {
            v.setIsDefault(0);
            vehicleMapper.updateById(v);
        }
    }
}
