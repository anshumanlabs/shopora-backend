package com.shopora.user;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class UserServiceApplication {
  private static final Logger log = LoggerFactory.getLogger(UserServiceApplication.class);


  static void main(String[] args) {
    log.info("Starting User Service");
    SpringApplication.run(UserServiceApplication.class, args);
    log.info("User Service started");
  }
}
