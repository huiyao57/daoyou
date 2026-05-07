package com.scenic.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class KnowledgeBase {
    private Integer id;
    private String type;
    private String title;    // 对应前端修改后的 name="title"
    private String content;  // 对应前端修改后的 name="content"
    private String spotId;   // 对应数据库 varchar 类型
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}