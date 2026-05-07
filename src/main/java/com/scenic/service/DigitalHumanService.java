package com.scenic.service;
import com.scenic.entity.DigitalHumanConfig;

public interface DigitalHumanService {
    DigitalHumanConfig getActiveConfig();
    void saveConfig(DigitalHumanConfig config);
}