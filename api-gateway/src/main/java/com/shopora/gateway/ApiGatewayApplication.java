package com.shopora.gateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ApiGatewayApplication {
  private static final Logger log = LoggerFactory.getLogger(ApiGatewayApplication.class);

  public static void main(String[] args) {
    MDC.put("serviceName", "api-gateway");
    log.info("Starting API Gateway");
    SpringApplication.run(ApiGatewayApplication.class, args);
    log.info("API Gateway started");
  }
}
