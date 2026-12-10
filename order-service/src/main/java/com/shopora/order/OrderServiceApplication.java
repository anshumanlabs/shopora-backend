package com.shopora.order;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableJpaRepositories
@EnableScheduling
public class OrderServiceApplication {
  private static final Logger log = LoggerFactory.getLogger(OrderServiceApplication.class);

  public static void main(String[] args) {
    MDC.put("serviceName", "order-service");
    SpringApplication.run(OrderServiceApplication.class, args);
    log.info("Order Service started");
  }
}
