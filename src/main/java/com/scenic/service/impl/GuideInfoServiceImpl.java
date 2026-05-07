package com.scenic.service.impl;

import com.scenic.entity.GuideInfo;
import com.scenic.mapper.GuideInfoMapper;
import com.scenic.service.GuideInfoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class GuideInfoServiceImpl implements GuideInfoService {

    @Autowired
    private GuideInfoMapper guideInfoMapper;

    @Override
    public List<GuideInfo> getAll() {
        return guideInfoMapper.findAll();
    }
}