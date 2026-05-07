package com.scenic.mapper;

import com.scenic.entity.GuideInfo;
import org.apache.ibatis.annotations.Select;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface GuideInfoMapper {
    @Select("SELECT * FROM guide_info")
    List<GuideInfo> findAll();
}