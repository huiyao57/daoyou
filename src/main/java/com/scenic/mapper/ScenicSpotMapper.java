package com.scenic.mapper;

import com.scenic.entity.ScenicSpot;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;  // 我加的

@Mapper
public interface ScenicSpotMapper {

    // 根据景点ID查询（详情页）
    @Select("SELECT * FROM scenic_spot WHERE spot_id = #{spotId}")
    ScenicSpot getById(String spotId);

    // 查询所有景点（列表页） ← 我只加了这个
    @Select("SELECT * FROM scenic_spot")
    List<ScenicSpot> listAll();

}