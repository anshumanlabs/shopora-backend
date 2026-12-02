package com.shopora.order.model;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.NotBlank;

@Embeddable
public class ShippingAddress {
  private static final Logger log = LoggerFactory.getLogger(ShippingAddress.class);

  @NotBlank private String fullName;
  @NotBlank private String email;
  @NotBlank private String phone;
  @NotBlank private String address;
  @NotBlank private String city;
  @NotBlank private String state;
  @NotBlank private String pincode;

  public ShippingAddress() {}

  public ShippingAddress(
      String fullName,
      String email,
      String phone,
      String address,
      String city,
      String state,
      String pincode) {
    this.fullName = fullName;
    this.email = email;
    this.phone = phone;
    this.address = address;
    this.city = city;
    this.state = state;
    this.pincode = pincode;
  }

  public String getFullName() {
    return fullName;
  }

  public void setFullName(String fullName) {
    this.fullName = fullName;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }

  public String getPhone() {
    return phone;
  }

  public void setPhone(String phone) {
    this.phone = phone;
  }

  public String getAddress() {
    return address;
  }

  public void setAddress(String address) {
    this.address = address;
  }

  public String getCity() {
    return city;
  }

  public void setCity(String city) {
    this.city = city;
  }

  public String getState() {
    return state;
  }

  public void setState(String state) {
    this.state = state;
  }

  public String getPincode() {
    return pincode;
  }

  public void setPincode(String pincode) {
    this.pincode = pincode;
  }
}
