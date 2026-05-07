//游览攻略，门票，数据库
package com.scenic.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class GuideInfo {
    private Integer id;
    private String ticketType;
    private String ticketPrice;
    private String ticketDesc;
    private String showName;
    private String showTime;
    private String showDesc;
    private String foodInfo;
    private String hotelInfo;
    private String travelTips;
    private LocalDateTime createTime;
}