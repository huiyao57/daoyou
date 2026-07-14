package com.scenic.entity;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class DigitalHumanConfig {
    private Integer id;
    private String avatarUrl;
    private String imageUrl;
    private String clothingStyle;
    private String voiceType;
    private String sceneStyle;
    private Integer isActive;
    private LocalDateTime updateTime;
}