package com.scenic.service.impl;
import com.scenic.entity.DigitalHumanConfig;
import com.scenic.mapper.DigitalHumanConfigMapper;
import com.scenic.service.DigitalHumanService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class DigitalHumanServiceImpl implements DigitalHumanService {
    @Autowired
    private DigitalHumanConfigMapper mapper;

    @Override
    public DigitalHumanConfig getActiveConfig() {
        return mapper.getActiveOne();
    }

    @Override
    public void saveConfig(DigitalHumanConfig config) {
        mapper.saveOrUpdate(config);
    }
}