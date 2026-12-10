package com.shopora.order.config;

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
  public OpenAPI orderOpenAPI() {
    return new OpenAPI()
        .addServersItem(new Server().url("http://localhost:8083").description("Order Service"))
        .addServersItem(new Server().url("http://localhost:8080").description("API Gateway"))
        .info(
            new Info()
                .title("Shopora Order Service")
                .version("1.0.0")
                .description(
                    "REST API for order management, cart, wishlist, and shipping addresses")
                .license(
                    new License()
                        .name("Apache 2.0")
                        .url("https://www.apache.org/licenses/LICENSE-2.0")))
        .addTagsItem(
            new Tag().name("Orders").description("Order creation, retrieval, and management"))
        .addTagsItem(new Tag().name("Cart").description("Shopping cart operations"))
        .addTagsItem(new Tag().name("Wishlist").description("Wishlist management"))
        .addTagsItem(new Tag().name("Shipping Addresses").description("Shipping address CRUD"));
  }
}
