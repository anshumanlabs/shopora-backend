package com.shopora.catalog.product;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "comments")
public class Comment {
  private static final Logger log = LoggerFactory.getLogger(Comment.class);

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @NotBlank
  @Column(nullable = false)
  private String userName;

  @Column(nullable = true)
  private String userId;

  @Column(nullable = false)
  private Integer rating;

  @NotBlank
  @Column(nullable = false, columnDefinition = "TEXT")
  private String comment;

  @Column(nullable = false)
  private LocalDate date;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "product_id", nullable = false)
  @JsonIgnore
  private Product product;

  public Comment() {}

  public Comment(String userName, Integer rating, String comment, LocalDate date) {
    this.userName = userName;
    this.rating = rating;
    this.comment = comment;
    this.date = date;
    this.userId = UUID.randomUUID().toString();
  }

  public Comment(
      String userName, String userId, Integer rating, String comment, LocalDate date) {
    this.userName = userName;
    this.userId = userId;
    this.rating = rating;
    this.comment = comment;
    this.date = date;
  }

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public String getUserName() {
    return userName;
  }

  public void setUserName(String userName) {
    this.userName = userName;
  }

  public String getUserId() {
    return userId;
  }

  public void setUserId(String userId) {
    this.userId = userId;
  }

  public Integer getRating() {
    return rating;
  }

  public void setRating(Integer rating) {
    this.rating = rating;
  }

  public String getComment() {
    return comment;
  }

  public void setComment(String comment) {
    this.comment = comment;
  }

  public LocalDate getDate() {
    return date;
  }

  public void setDate(LocalDate date) {
    this.date = date;
  }

  public Product getProduct() {
    return product;
  }

  public void setProduct(Product product) {
    this.product = product;
  }
}
