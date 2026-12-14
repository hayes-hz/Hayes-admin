package com.suqian.hayes;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@EnableAsync
@MapperScan("com.suqian.hayes.mapper")
@SpringBootApplication
public class HayesApplication {

    public static void main(String[] args) {
        SpringApplication.run(HayesApplication.class, args);
    }
}
