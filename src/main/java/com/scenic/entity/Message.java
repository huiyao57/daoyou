package com.scenic.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Message {
    private Integer id;
    private String username;
    private String phone;
    private String content;
    private LocalDateTime createTime;
}