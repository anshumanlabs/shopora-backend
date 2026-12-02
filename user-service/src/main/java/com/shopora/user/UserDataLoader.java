package com.shopora.user;

import com.shopora.user.entity.Role;
import com.shopora.user.entity.User;
import com.shopora.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class UserDataLoader implements CommandLineRunner {
  private static final Logger log = LoggerFactory.getLogger(UserDataLoader.class);


  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;

  public UserDataLoader(UserRepository userRepository, PasswordEncoder passwordEncoder) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
  }

  @Override
  public void run(String... args) {
    if (userRepository.existsByEmailIgnoreCase("anshuman@gmail.com")) {
      log.info("UserDataLoader: seed user already exists, skipping");
      return;
    }

    log.info("UserDataLoader: seeding default user");
    User user = new User();
    user.setName("Anshumansingh");
    user.setEmail("anshuman@gmail.com");
    user.setPassword(passwordEncoder.encode("Testuser@95"));
    user.setRole(Role.CUSTOMER);
    user.setEnabled(true);

    userRepository.save(user);
    log.info("UserDataLoader: default user seeded successfully email=anshuman@gmail.com");
  }
}
