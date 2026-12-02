package com.shopora.catalog.product;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;

@Entity
@Table(name = "sellers")
public class Seller {
  private static final Logger log = LoggerFactory.getLogger(Seller.class);

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @NotBlank
  @Column(nullable = false)
  private String sellerId;

  @NotBlank
  @Column(nullable = false)
  private String name;

  @NotBlank
  @Column(nullable = false)
  private String businessName;

  @NotBlank
  @Column(nullable = false, length = 20)
  private String gstin;

  @Column(nullable = false)
  private Double rating = 0.0;

  @Column(nullable = false)
  private Integer totalReviews = 0;

  @NotBlank
  @Column(nullable = false)
  private String location;

  @Column(length = 100)
  private String supportEmail;

  @Column(length = 20)
  private String supportPhone;

  @Column(nullable = false)
  private Boolean verified = false;

  @Column(nullable = false)
  private String dispatchTime;

  public Seller() {}

  public Seller(
      String sellerId,
      String name,
      String businessName,
      String gstin,
      Double rating,
      Integer totalReviews,
      String location,
      String supportEmail,
      String supportPhone,
      Boolean verified,
      String dispatchTime) {
    this.sellerId = sellerId;
    this.name = name;
    this.businessName = businessName;
    this.gstin = gstin;
    this.rating = rating;
    this.totalReviews = totalReviews;
    this.location = location;
    this.supportEmail = supportEmail;
    this.supportPhone = supportPhone;
    this.verified = verified;
    this.dispatchTime = dispatchTime;
  }

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public String getSellerId() {
    return sellerId;
  }

  public void setSellerId(String sellerId) {
    this.sellerId = sellerId;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getBusinessName() {
    return businessName;
  }

  public void setBusinessName(String businessName) {
    this.businessName = businessName;
  }

  public String getGstin() {
    return gstin;
  }

  public void setGstin(String gstin) {
    this.gstin = gstin;
  }

  public Double getRating() {
    return rating;
  }

  public void setRating(Double rating) {
    this.rating = rating;
  }

  public Integer getTotalReviews() {
    return totalReviews;
  }

  public void setTotalReviews(Integer totalReviews) {
    this.totalReviews = totalReviews;
  }

  public String getLocation() {
    return location;
  }

  public void setLocation(String location) {
    this.location = location;
  }

  public String getSupportEmail() {
    return supportEmail;
  }

  public void setSupportEmail(String supportEmail) {
    this.supportEmail = supportEmail;
  }

  public String getSupportPhone() {
    return supportPhone;
  }

  public void setSupportPhone(String supportPhone) {
    this.supportPhone = supportPhone;
  }

  public Boolean getVerified() {
    return verified;
  }

  public void setVerified(Boolean verified) {
    this.verified = verified;
  }

  public String getDispatchTime() {
    return dispatchTime;
  }

  public void setDispatchTime(String dispatchTime) {
    this.dispatchTime = dispatchTime;
  }
}
