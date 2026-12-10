package com.smartpark.module.member.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpark.module.member.entity.Coupon;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface CouponMapper extends BaseMapper<Coupon> {

    @Update("UPDATE coupon SET remain_count = remain_count - 1 WHERE id = #{couponId} AND remain_count > 0 AND status = 1")
    int decrementRemainCount(@Param("couponId") Long couponId);
}
