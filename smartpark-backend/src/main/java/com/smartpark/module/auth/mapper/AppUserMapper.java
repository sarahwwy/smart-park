package com.smartpark.module.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpark.module.auth.entity.AppUser;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;

public interface AppUserMapper extends BaseMapper<AppUser> {

    @Update("UPDATE appuser SET balance = balance - #{amount} WHERE id = #{userId} AND balance >= #{amount}")
    int deductBalance(@Param("userId") Long userId, @Param("amount") BigDecimal amount);

    @Update("UPDATE appuser SET balance = balance + #{amount} WHERE id = #{userId}")
    int addBalance(@Param("userId") Long userId, @Param("amount") BigDecimal amount);
}
