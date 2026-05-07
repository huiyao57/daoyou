package com.scenic.service;

import com.scenic.entity.ScenicSpot;
import java.util.List;

public interface ScenicSpotService {

    // 根据ID查单个景点（详情页用）
    ScenicSpot getById(String spotId);

    // 查询所有景点（列表页用）
    List<ScenicSpot> listAll();
}