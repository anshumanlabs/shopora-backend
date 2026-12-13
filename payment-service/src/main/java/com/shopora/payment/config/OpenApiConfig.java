package com.shopora.payment.config;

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
  public OpenAPI paymentOpenAPI() {
    return new OpenAPI()
        .addServersItem(new Server().url("http://localhost:8084").description("Payment Service"))
        .addServersItem(
            new Server().url("http://localhost:8085").description("Payment Service (alt)"))
        .addServersItem(new Server().url("http://localhost:8080").description("API Gateway"))
        .info(
            new Info()
                .title("Shopora Payment Service")
                .version("1.0.0")
                .description("REST API for payment processing and card validation")
                .license(
                    new License()
                        .name("Apache 2.0")
                        .url("https://www.apache.org/licenses/LICENSE-2.0")))
        .addTagsItem(
            new Tag()
                .name("Payments")
                .description("Payment processing, verification, and callbacks"));
  }
}
