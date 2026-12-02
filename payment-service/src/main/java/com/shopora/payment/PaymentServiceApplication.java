package com.shopora.payment;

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
public class PaymentServiceApplication {
  private static final Logger log = LoggerFactory.getLogger(PaymentServiceApplication.class);

  public static void main(String[] args) {
    MDC.put("serviceName", "payment-service");
    log.info("Starting Payment Service");
    SpringApplication.run(PaymentServiceApplication.class, args);
    log.info("Payment Service started");
  }
}
