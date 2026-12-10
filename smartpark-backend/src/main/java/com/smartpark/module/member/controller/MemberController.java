package com.smartpark.module.member.controller;

import com.smartpark.common.api.Result;
import com.smartpark.module.member.entity.Coupon;
import com.smartpark.module.member.entity.MonthlyCard;
import com.smartpark.module.member.entity.UserCoupon;
import com.smartpark.module.member.service.MemberService;
import com.smartpark.security.UserContext;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;

    @PostMapping("/api/mp/wallet/recharge")
    public Result<Map<String, Object>> recharge(@RequestBody RechargeReq req) {
        return Result.ok(memberService.recharge(UserContext.getUserId(), req.getAmount(), req.getChannel()));
    }

    @GetMapping("/api/mp/monthly-cards")
    public Result<List<MonthlyCard>> myCards() {
        return Result.ok(memberService.listUserMonthlyCards(UserContext.getUserId()));
    }

    @PostMapping("/api/mp/monthly-cards/buy")
    public Result<MonthlyCard> buyCard(@RequestBody BuyCardReq req) {
        return Result.ok(memberService.buyMonthlyCard(
                UserContext.getUserId(), req.getLotId(), req.getPlateNumber(), req.getCardType(), req.getPayChannel()));
    }

    @PostMapping("/api/mp/monthly-cards/{id}/renew")
    public Result<MonthlyCard> renewCard(@PathVariable Long id, @RequestBody RenewCardReq req) {
        return Result.ok(memberService.renewMonthlyCard(
                UserContext.getUserId(), id, req.getCardType(), req.getPayChannel()));
    }

    @GetMapping("/api/mp/coupons/available")
    public Result<List<Coupon>> availableCoupons() {
        return Result.ok(memberService.listAvailableCoupons());
    }

    @GetMapping("/api/mp/coupons/mine")
    public Result<List<Map<String, Object>>> myCoupons(@RequestParam(required = false) String status) {
        return Result.ok(memberService.listUserCoupons(UserContext.getUserId(), status));
    }

    @PostMapping("/api/mp/coupons/{couponId}/claim")
    public Result<UserCoupon> claimCoupon(@PathVariable Long couponId) {
        return Result.ok(memberService.claimCoupon(UserContext.getUserId(), couponId));
    }

    @GetMapping("/api/admin/monthly-cards")
    public Result<List<MonthlyCard>> adminCards() {
        return Result.ok(memberService.listAllMonthlyCards());
    }

    @GetMapping("/api/admin/coupons")
    public Result<List<Coupon>> adminCoupons() {
        return Result.ok(memberService.adminListCoupons());
    }

    @PostMapping("/api/admin/coupons")
    public Result<Coupon> adminCreateCoupon(@RequestBody Coupon coupon) {
        coupon.setId(null);
        return Result.ok(memberService.adminSaveCoupon(coupon));
    }

    @Data
    public static class RechargeReq {
        private BigDecimal amount;
        private String channel;
    }

    @Data
    public static class BuyCardReq {
        private Long lotId;
        private String plateNumber;
        private String cardType;
        private String payChannel;
    }

    @Data
    public static class RenewCardReq {
        private String cardType;
        private String payChannel;
    }
}
