package com.smartpark.module.auth.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpark.common.api.Result;
import com.smartpark.module.auth.entity.AppUser;
import com.smartpark.module.auth.entity.Vehicle;
import com.smartpark.module.auth.mapper.AppUserMapper;
import com.smartpark.module.auth.mapper.VehicleMapper;
import com.smartpark.module.auth.service.AuthService;
import com.smartpark.module.message.entity.Notification;
import com.smartpark.module.message.mapper.NotificationMapper;
import com.smartpark.security.UserContext;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final AppUserMapper appUserMapper;
    private final VehicleMapper vehicleMapper;
    private final NotificationMapper notificationMapper;

    @PostMapping("/api/auth/login")
    public Result<Map<String, Object>> login(@RequestBody LoginReq req) {
        return Result.ok(authService.login(req.getUsername(), req.getPassword()));
    }

    @PostMapping("/api/auth/register")
    public Result<Map<String, Object>> register(@RequestBody RegisterReq req) {
        return Result.ok(authService.register(req.getUsername(), req.getPassword(), req.getNickname(), req.getPhone()));
    }

    @PostMapping("/api/auth/wx-login")
    public Result<Map<String, Object>> wxLogin(@RequestBody Map<String, String> body) {
        return Result.ok(authService.wxLogin(body.get("code")));
    }

    @GetMapping("/api/mp/profile")
    public Result<Map<String, Object>> profile() {
        return Result.ok(authService.getProfile(UserContext.getUserId()));
    }

    @GetMapping("/api/mp/vehicles")
    public Result<List<Vehicle>> myVehicles() {
        return Result.ok(vehicleMapper.selectList(
                new LambdaQueryWrapper<Vehicle>()
                        .eq(Vehicle::getUserId, UserContext.getUserId())
                        .orderByDesc(Vehicle::getIsDefault)
                        .orderByDesc(Vehicle::getId)
        ));
    }

    @PostMapping("/api/mp/vehicles")
    public Result<Vehicle> addVehicle(@RequestBody Vehicle vehicle) {
        return Result.ok(authService.addVehicle(UserContext.getUserId(), vehicle));
    }

    @PutMapping("/api/mp/vehicles/{id}/default")
    public Result<Void> setDefaultVehicle(@PathVariable Long id) {
        authService.setDefaultVehicle(UserContext.getUserId(), id);
        return Result.ok();
    }

    @DeleteMapping("/api/mp/vehicles/{id}")
    public Result<Void> deleteVehicle(@PathVariable Long id) {
        authService.deleteVehicle(UserContext.getUserId(), id);
        return Result.ok();
    }

    @GetMapping("/api/mp/notifications")
    public Result<List<Notification>> myNotifications() {
        return Result.ok(notificationMapper.selectList(
                new LambdaQueryWrapper<Notification>()
                        .eq(Notification::getUserId, UserContext.getUserId())
                        .orderByDesc(Notification::getCreateTime)
                        .last("LIMIT 20")
        ));
    }

    @GetMapping("/api/admin/accounts")
    public Result<List<AppUser>> adminAccounts(@RequestParam(required = false) String keyword) {
        LambdaQueryWrapper<AppUser> qw = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like(AppUser::getUsername, keyword)
                    .or().like(AppUser::getNickname, keyword)
                    .or().like(AppUser::getPhone, keyword));
        }
        qw.orderByDesc(AppUser::getId);
        return Result.ok(appUserMapper.selectList(qw));
    }

    @PutMapping("/api/admin/accounts/{id}/status")
    public Result<Void> updateAccountStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        AppUser user = appUserMapper.selectById(id);
        if (user != null) {
            user.setStatus(body.getOrDefault("status", 1));
            appUserMapper.updateById(user);
        }
        return Result.ok();
    }

    @GetMapping("/api/admin/vehicles")
    public Result<List<Vehicle>> adminVehicles(@RequestParam(required = false) String plateNumber) {
        LambdaQueryWrapper<Vehicle> qw = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(plateNumber)) {
            qw.like(Vehicle::getPlateNumber, plateNumber.trim().toUpperCase());
        }
        qw.orderByDesc(Vehicle::getId);
        return Result.ok(vehicleMapper.selectList(qw));
    }

    @Data
    public static class LoginReq {
        private String username;
        private String password;
    }

    @Data
    public static class RegisterReq {
        private String username;
        private String password;
        private String nickname;
        private String phone;
    }
}
