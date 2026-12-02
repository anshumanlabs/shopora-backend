package com.shopora.cardvalidation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class CardValidationApplication {
  private static final Logger log = LoggerFactory.getLogger(CardValidationApplication.class);

  public static void main(String[] args) {
    log.info("Starting Card Validation Service");
    SpringApplication.run(CardValidationApplication.class, args);
    log.info("Card Validation Service started");
  }
}
