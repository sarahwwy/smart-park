package com.smartpark.module.parking.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpark.module.parking.entity.ParkingLot;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface ParkingLotMapper extends BaseMapper<ParkingLot> {

    @Update("UPDATE parkinglot SET available_spaces = GREATEST(0, available_spaces - 1) WHERE id = #{lotId}")
    int decrementAvailable(@Param("lotId") Long lotId);

    @Update("UPDATE parkinglot SET available_spaces = LEAST(total_spaces, available_spaces + 1) WHERE id = #{lotId}")
    int incrementAvailable(@Param("lotId") Long lotId);
}
