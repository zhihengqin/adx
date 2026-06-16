package com.qzh.adx;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@MapperScan({"com.qzh.adx.material.mapper", "com.qzh.adx.nika.mapper"})
public class AdxApplication {

    public static void main(String[] args) {
        SpringApplication.run(AdxApplication.class, args);
        System.out.println(" 启动成功！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！ ");
    }

}
