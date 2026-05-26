package com.hydro.app;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
@ComponentScan(basePackages = "com.hydro")
@MapperScan({"com.hydro.**.mapper", "com.hydro.common.notification.mapper"})
public class HydroApplication {
    public static void main(String[] args) {
        SpringApplication.run(HydroApplication.class, args);
    }
}
