package com.smartpark.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI smartParkOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("SmartPark 智慧停车 API")
                        .version("0.1.0")
                        .description("基于 Spring Boot 3 + Vue 3 + Uniapp 的智慧停车系统接口文档"));
    }
}
