package com.afterschool;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 中小学课后服务选课与经费管理系统启动类。
 * 通道 1：后端固定 8080（见 pipeline/RUN_PROMPT.md 通道表）。
 */
@SpringBootApplication
@MapperScan("com.afterschool.mapper")
public class AfterSchoolApplication {

    public static void main(String[] args) {
        SpringApplication.run(AfterSchoolApplication.class, args);
    }
}
