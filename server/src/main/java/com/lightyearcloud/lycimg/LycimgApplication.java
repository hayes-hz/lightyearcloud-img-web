package com.lightyearcloud.lycimg;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 光年云图后端启动入口。
 * 默认端口 8080：同时提供 /api/** 接口与前端静态资源（web 工程构建产物）。
 */
@SpringBootApplication
public class LycimgApplication {
    public static void main(String[] args) {
        SpringApplication.run(LycimgApplication.class, args);
    }
}
