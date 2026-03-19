package com.rec.rec.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * SpringDoc OpenAPI 配置
 */
@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI recOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("推荐算法服务 API")
                        .description("Amazon Product Recommendation System - rec-rec 推荐服务接口文档")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("rec-team")
                                .email("rec@example.com")));
    }
}
