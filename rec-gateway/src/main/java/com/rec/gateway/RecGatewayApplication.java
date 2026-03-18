package com.rec.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * 网关服务启动类
 */
@SpringBootApplication
@EnableDiscoveryClient
public class RecGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(RecGatewayApplication.class, args);
    }
}
