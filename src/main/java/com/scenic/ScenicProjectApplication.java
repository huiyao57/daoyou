package com.scenic;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.scenic.mapper") // 必须加这一行！
public class ScenicProjectApplication {
    public static void main(String[] args) {
        SpringApplication.run(ScenicProjectApplication.class, args);
    }
}