package com.scenic.service.impl;

import com.scenic.entity.ScenicSpot;
import com.scenic.mapper.ScenicSpotMapper;
import com.scenic.service.ScenicSpotService;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;  // 必须加这个

@Service
public class ScenicSpotServiceImpl implements ScenicSpotService {

    @Autowired
    private ScenicSpotMapper scenicSpotMapper;

    @Override
    public ScenicSpot getById(String spotId) {
        return scenicSpotMapper.getById(spotId);
    }

    // ======================== 我只加了这一段 ========================
    @Override
    public List<ScenicSpot> listAll() {
        return scenicSpotMapper.listAll();
    }
}