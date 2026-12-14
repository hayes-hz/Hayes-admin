package com.suqian.hayes.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 接口文档：http://127.0.0.1:8081/api/swagger-ui/index.html
 * 只在 dev 用，生产可加 @Profile 关掉。
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI hayesOpenApi() {
        return new OpenAPI().info(new Info()
                .title("hayes-admin API")
                .version("0.2.0")
                .description("单人后台底座：认证 / 用户 / 角色 / 菜单 / 字典 / 参数 / 日志 / 文件")
                .license(new License().name("MIT")));
    }
}
