package com.shopora.user.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

  @Bean
  public OpenAPI userOpenAPI() {
    return new OpenAPI()
        .addServersItem(new Server().url("http://localhost:8082").description("User Service"))
        .addServersItem(new Server().url("http://localhost:8080").description("API Gateway"))
        .info(
            new Info()
                .title("Shopora User Service")
                .version("1.0.0")
                .description(
                    "REST API for authentication, profile management, and address management")
                .license(
                    new License()
                        .name("Apache 2.0")
                        .url("https://www.apache.org/licenses/LICENSE-2.0")))
        .addTagsItem(
            new Tag()
                .name("Authentication")
                .description("User registration, login, token refresh, and password reset"))
        .addTagsItem(new Tag().name("Users").description("User profile and address management"));
  }
}
