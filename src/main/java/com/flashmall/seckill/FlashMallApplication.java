package com.flashmall.seckill;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.flashmall.seckill.mapper")
public class FlashMallApplication {
    public static void main(String[] args) {
        SpringApplication.run(FlashMallApplication.class, args);
    }
}
