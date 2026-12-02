package com.shopora.user.entity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "user_addresses")
public class Address {
  private static final Logger log = LoggerFactory.getLogger(Address.class);


  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(nullable = false)
  private UUID userId;

  @Column(nullable = false, length = 120)
  private String fullName;

  @Column(nullable = false, length = 180)
  private String email;

  @Column(nullable = false, length = 20)
  private String phone;

  @Column(nullable = false, length = 500)
  private String address;

  @Column(nullable = false, length = 100)
  private String city;

  @Column(nullable = false, length = 100)
  private String state;

  @Column(nullable = false, length = 12)
  private String pincode;

  @Column(nullable = false)
  private boolean defaultAddress;

  @Column(nullable = false)
  private LocalDateTime createdAt = LocalDateTime.now();

  protected Address() {}

  public Address(
      UUID userId,
      String fullName,
      String email,
      String phone,
      String address,
      String city,
      String state,
      String pincode,
      boolean defaultAddress) {

    this.userId = userId;
    this.fullName = fullName;
    this.email = email;
    this.phone = phone;
    this.address = address;
    this.city = city;
    this.state = state;
    this.pincode = pincode;
    this.defaultAddress = defaultAddress;
    this.createdAt = LocalDateTime.now();
  }

  public void update(
      String fullName,
      String email,
      String phone,
      String address,
      String city,
      String state,
      String pincode,
      boolean defaultAddress) {

    this.fullName = fullName;
    this.email = email;
    this.phone = phone;
    this.address = address;
    this.city = city;
    this.state = state;
    this.pincode = pincode;
    this.defaultAddress = defaultAddress;
  }

  public UUID getId() {
    return id;
  }

  public UUID getUserId() {
    return userId;
  }

  public String getFullName() {
    return fullName;
  }

  public String getEmail() {
    return email;
  }

  public String getPhone() {
    return phone;
  }

  public String getAddress() {
    return address;
  }

  public String getCity() {
    return city;
  }

  public String getState() {
    return state;
  }

  public String getPincode() {
    return pincode;
  }

  public boolean isDefaultAddress() {
    return defaultAddress;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public void setDefaultAddress(boolean defaultAddress) {
    this.defaultAddress = defaultAddress;
  }
}