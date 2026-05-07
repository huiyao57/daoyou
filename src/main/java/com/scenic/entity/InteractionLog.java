package com.scenic.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class InteractionLog {
    private Integer id;
    private String userQuestion;
    private String aiAnswer;
    private String emotionTag;
    private LocalDateTime createTime;
    private String spotId;
}