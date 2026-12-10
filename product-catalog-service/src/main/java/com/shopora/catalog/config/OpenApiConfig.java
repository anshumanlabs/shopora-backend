package com.shopora.catalog.config;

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
  public OpenAPI productCatalogOpenAPI() {
    return new OpenAPI()
        .addServersItem(
            new Server().url("http://localhost:8081").description("Product Catalog Service"))
        .addServersItem(new Server().url("http://localhost:8080").description("API Gateway"))
        .info(
            new Info()
                .title("Shopora Product Catalog Service")
                .version("1.0.0")
                .description(
                    "REST API for product listing, stock reservation/restore, and product reviews")
                .license(
                    new License()
                        .name("Apache 2.0")
                        .url("https://www.apache.org/licenses/LICENSE-2.0")))
        .addTagsItem(
            new Tag()
                .name("Product Catalog")
                .description(
                    "Product listing, retrieval, stock reservation/restore, and CRUD operations"))
        .addTagsItem(
            new Tag()
                .name("Product Reviews")
                .description("Product comment/review operations (purchase-gated)"));
  }
}
