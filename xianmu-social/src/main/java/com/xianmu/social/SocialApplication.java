package com.xianmu.social;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.ComponentScan;
@SpringBootApplication @EnableDiscoveryClient @EnableFeignClients
@MapperScan("com.xianmu.social.mapper") @ComponentScan(basePackages="com.xianmu")
public class SocialApplication { public static void main(String[] args) { SpringApplication.run(SocialApplication.class, args); } }
