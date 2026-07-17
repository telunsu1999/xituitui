package com.xituitui;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 喜推推 AaaS 本地生活服务平台 - 启动类
 */
@EnableAsync
@EnableScheduling
@SpringBootApplication
public class XituituiApplication {

    public static void main(String[] args) {
        SpringApplication.run(XituituiApplication.class, args);
    }
}
