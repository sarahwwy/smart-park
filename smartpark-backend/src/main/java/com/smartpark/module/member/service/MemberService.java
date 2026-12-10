package com.smartpark.module.member.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpark.common.exception.BizException;
import com.smartpark.module.auth.entity.AppUser;
import com.smartpark.module.auth.mapper.AppUserMapper;
import com.smartpark.module.member.entity.*;
import com.smartpark.module.member.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MemberService {

    private final AppUserMapper userMapper;
    private final RechargeRecordMapper rechargeRecordMapper;
    private final ConsumeRecordMapper consumeRecordMapper;
    private final MonthlyCardMapper monthlyCardMapper;
    private final CouponMapper couponMapper;
    private final UserCouponMapper userCouponMapper;

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> recharge(Long userId, BigDecimal amount, String channel) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException("充值金额必须大于 0");
        }
        AppUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        BigDecimal before = user.getBalance();
        userMapper.addBalance(userId, amount);
        BigDecimal after = before.add(amount);

        RechargeRecord record = new RechargeRecord();
        record.setUserId(userId);
        record.setAmount(amount);
        record.setBalanceBefore(before);
        record.setBalanceAfter(after);
        record.setChannel(StringUtils.hasText(channel) ? channel : "WECHAT_SIMULATED");
        rechargeRecordMapper.insert(record);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("balance", after);
        res.put("record", record);
        return res;
    }

    public List<MonthlyCard> listUserMonthlyCards(Long userId) {
        return monthlyCardMapper.selectList(
                new LambdaQueryWrapper<MonthlyCard>()
                        .eq(MonthlyCard::getUserId, userId)
                        .orderByDesc(MonthlyCard::getId)
        );
    }

    public List<MonthlyCard> listAllMonthlyCards() {
        return monthlyCardMapper.selectList(
                new LambdaQueryWrapper<MonthlyCard>().orderByDesc(MonthlyCard::getId)
        );
    }

    @Transactional(rollbackFor = Exception.class)
    public MonthlyCard buyMonthlyCard(Long userId, Long lotId, String plateNumber, String cardType, String payChannel) {
        if (lotId == null || !StringUtils.hasText(plateNumber)) {
            throw new BizException("停车场和车牌号不能为空");
        }
        String type = normalizeCardType(cardType);
        BigDecimal price = priceForCardType(type);
        int months = monthsForCardType(type);

        chargeWalletIfBalance(userId, price, payChannel, "MC_BUY_" + System.currentTimeMillis());

        LocalDate start = LocalDate.now();
        MonthlyCard card = new MonthlyCard();
        card.setUserId(userId);
        card.setLotId(lotId);
        card.setPlateNumber(plateNumber.trim().toUpperCase());
        card.setCardType(type);
        card.setPrice(price);
        card.setStartDate(start);
        card.setEndDate(start.plusMonths(months));
        card.setStatus("ACTIVE");
        monthlyCardMapper.insert(card);
        return card;
    }

    /**
     * 月卡/季卡/年卡续费：未过期从原 endDate 顺延，已过期从当天起算，彻底修复原资料日期计算 Bug。
     */
    @Transactional(rollbackFor = Exception.class)
    public MonthlyCard renewMonthlyCard(Long userId, Long cardId, String cardType, String payChannel) {
        MonthlyCard card = monthlyCardMapper.selectById(cardId);
        if (card == null || !card.getUserId().equals(userId)) {
            throw new BizException(404, "月卡不存在");
        }
        String type = normalizeCardType(cardType);
        BigDecimal price = priceForCardType(type);
        int months = monthsForCardType(type);

        chargeWalletIfBalance(userId, price, payChannel, "MC_RENEW_" + cardId + "_" + System.currentTimeMillis());

        LocalDate today = LocalDate.now();
        LocalDate baseDate = (card.getEndDate() != null && card.getEndDate().isAfter(today))
                ? card.getEndDate()
                : today;
        if (card.getEndDate() == null || !card.getEndDate().isAfter(today)) {
            card.setStartDate(today);
        }
        card.setCardType(type);
        card.setPrice(price);
        card.setEndDate(baseDate.plusMonths(months));
        card.setStatus("ACTIVE");
        monthlyCardMapper.updateById(card);
        return card;
    }

    public List<Coupon> listAvailableCoupons() {
        LocalDate today = LocalDate.now();
        return couponMapper.selectList(
                new LambdaQueryWrapper<Coupon>()
                        .eq(Coupon::getStatus, 1)
                        .gt(Coupon::getRemainCount, 0)
                        .ge(Coupon::getValidEnd, today)
                        .orderByAsc(Coupon::getId)
        );
    }

    public List<Map<String, Object>> listUserCoupons(Long userId, String status) {
        LambdaQueryWrapper<UserCoupon> qw = new LambdaQueryWrapper<UserCoupon>()
                .eq(UserCoupon::getUserId, userId);
        if (StringUtils.hasText(status) && !"ALL".equalsIgnoreCase(status)) {
            qw.eq(UserCoupon::getStatus, status);
        }
        qw.orderByDesc(UserCoupon::getId);
        List<UserCoupon> list = userCouponMapper.selectList(qw);
        return list.stream().map(uc -> {
            Coupon tpl = couponMapper.selectById(uc.getCouponId());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", uc.getId());
            item.put("couponId", uc.getCouponId());
            item.put("status", uc.getStatus());
            item.put("receiveTime", uc.getReceiveTime());
            item.put("useTime", uc.getUseTime());
            if (tpl != null) {
                item.put("name", tpl.getName());
                item.put("couponType", tpl.getCouponType());
                item.put("discountValue", tpl.getDiscountValue());
                item.put("minAmount", tpl.getMinAmount());
                item.put("validEnd", tpl.getValidEnd());
            }
            return item;
        }).collect(Collectors.toList());
    }

    @Transactional(rollbackFor = Exception.class)
    public UserCoupon claimCoupon(Long userId, Long couponId) {
        int decremented = couponMapper.decrementRemainCount(couponId);
        if (decremented == 0) {
            throw new BizException("优惠券已领完或已下架");
        }
        UserCoupon uc = new UserCoupon();
        uc.setUserId(userId);
        uc.setCouponId(couponId);
        uc.setStatus("UNUSED");
        uc.setReceiveTime(LocalDateTime.now());
        userCouponMapper.insert(uc);
        return uc;
    }

    public List<Coupon> adminListCoupons() {
        return couponMapper.selectList(new LambdaQueryWrapper<Coupon>().orderByDesc(Coupon::getId));
    }

    public Coupon adminSaveCoupon(Coupon coupon) {
        if (coupon.getValidStart() == null) coupon.setValidStart(LocalDate.now());
        if (coupon.getValidEnd() == null) coupon.setValidEnd(LocalDate.now().plusMonths(6));
        if (coupon.getRemainCount() == null) coupon.setRemainCount(coupon.getTotalCount());
        if (coupon.getStatus() == null) coupon.setStatus(1);
        if (coupon.getId() == null) {
            couponMapper.insert(coupon);
        } else {
            couponMapper.updateById(coupon);
        }
        return coupon;
    }

    private void chargeWalletIfBalance(Long userId, BigDecimal price, String payChannel, String bizNo) {
        if (!"WECHAT_SIMULATED".equalsIgnoreCase(payChannel)) {
            AppUser user = userMapper.selectById(userId);
            if (user == null) throw new BizException(404, "用户不存在");
            BigDecimal before = user.getBalance();
            int ok = userMapper.deductBalance(userId, price);
            if (ok == 0) {
                throw new BizException("钱包余额不足，请先充值或使用模拟微信支付");
            }
            ConsumeRecord cr = new ConsumeRecord();
            cr.setUserId(userId);
            cr.setBizType("MONTHLY_CARD");
            cr.setBizNo(bizNo);
            cr.setAmount(price);
            cr.setBalanceBefore(before);
            cr.setBalanceAfter(before.subtract(price));
            consumeRecordMapper.insert(cr);
        }
    }

    private String normalizeCardType(String t) {
        if (!StringUtils.hasText(t)) return "MONTH";
        return switch (t.trim().toUpperCase()) {
            case "QUARTER" -> "QUARTER";
            case "YEAR" -> "YEAR";
            default -> "MONTH";
        };
    }

    private BigDecimal priceForCardType(String t) {
        return switch (t) {
            case "QUARTER" -> new BigDecimal("550.00");
            case "YEAR" -> new BigDecimal("2000.00");
            default -> new BigDecimal("200.00");
        };
    }

    private int monthsForCardType(String t) {
        return switch (t) {
            case "QUARTER" -> 3;
            case "YEAR" -> 12;
            default -> 1;
        };
    }
}
