package com.scenic.entity;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class AdminUser {
    private Integer id;
    private String username;
    private String password;
    private LocalDateTime createTime;
}