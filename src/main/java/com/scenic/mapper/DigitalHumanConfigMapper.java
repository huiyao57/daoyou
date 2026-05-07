package com.scenic.mapper;
import com.scenic.entity.DigitalHumanConfig;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DigitalHumanConfigMapper {
    DigitalHumanConfig getActiveOne();
    int saveOrUpdate(DigitalHumanConfig entity);
}