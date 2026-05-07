package com.scenic.entity;

import lombok.Data;

@Data
public class ScenicSpot {
    private String spotId;
    private String scenicName;
    private String spotName;
    private String specificLocation;
    private String architectureParam;
    private String coreFunction;
    private String cultureConnotation;
    private String detailedIntro;
    private String highlights;
    private String openInfo;
    private String imgUrl; // 新增的景点图片路径
}