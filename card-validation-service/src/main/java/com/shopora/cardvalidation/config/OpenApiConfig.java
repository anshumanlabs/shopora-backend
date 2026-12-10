package com.shopora.cardvalidation.config;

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
  public OpenAPI cardValidationOpenAPI() {
    return new OpenAPI()
        .addServersItem(
            new Server().url("http://localhost:8085").description("Card Validation Service"))
        .addServersItem(new Server().url("http://localhost:8080").description("API Gateway"))
        .info(
            new Info()
                .title("Shopora Card Validation Service")
                .version("1.0.0")
                .description("REST API for card validation and fraud checks")
                .license(
                    new License()
                        .name("Apache 2.0")
                        .url("https://www.apache.org/licenses/LICENSE-2.0")))
        .addTagsItem(
            new Tag()
                .name("Card Validation")
                .description("Card number, expiry, CVV, and fraud validation"));
  }
}
