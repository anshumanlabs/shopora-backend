package com.shopora.catalog.product;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

@Entity
@Table(name = "products")
public class Product {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @NotBlank
  @Column(nullable = false)
  private String name;

  @NotBlank
  @Column(nullable = false, unique = true)
  private String sku;

  @NotBlank
  @Column(nullable = false)
  private String companyName;

  @NotBlank
  @Column(nullable = false)
  private String description;

  @NotBlank
  @Column(nullable = false)
  private String category;

  @NotNull
  @DecimalMin("0.00")
  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal price;

  @DecimalMin("0.00")
  @Column(precision = 12, scale = 2)
  @JsonProperty("oldPrice")
  private BigDecimal oldPrice;

  @NotBlank
  @Column(nullable = false)
  private String image;

  @Column(nullable = false)
  private Double rating = 0.0;

  @NotBlank
  @Column(nullable = false)
  private String warranty;

  @NotBlank
  @Column(nullable = false)
  private String descriptionShort;

  @Min(0)
  @Column(nullable = false)
  @JsonProperty("stock")
  private int stockQuantity;

  @Column(nullable = false)
  private boolean active = true;

  @Version
  @Column(nullable = false)
  private Long version = 0L;

  @ManyToOne(fetch = FetchType.EAGER, optional = false, cascade = CascadeType.PERSIST)
  @JoinColumn(name = "seller_id", nullable = false)
  private Seller seller;

  @OneToMany(
      fetch = FetchType.EAGER,
      mappedBy = "product",
      cascade = CascadeType.ALL,
      orphanRemoval = true)
  private java.util.List<Comment> comments;

  public Product() {}

  public Product(
      String name,
      String sku,
      String companyName,
      String description,
      String category,
      BigDecimal price,
      BigDecimal oldPrice,
      String image,
      Double rating,
      String warranty,
      String descriptionShort,
      int stockQuantity,
      Seller seller,
      java.util.List<Comment> comments) {
    this.name = name;
    this.sku = sku;
    this.companyName = companyName;
    this.description = description;
    this.category = category;
    this.price = price;
    this.oldPrice = oldPrice;
    this.image = image;
    this.rating = rating;
    this.warranty = warranty;
    this.descriptionShort = descriptionShort;
    this.stockQuantity = stockQuantity;
    this.seller = seller;
    this.comments = comments;
    if (comments != null) {
      comments.forEach(c -> c.setProduct(this));
    }
  }

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getSku() {
    return sku;
  }

  public void setSku(String sku) {
    this.sku = sku;
  }

  public String getCompanyName() {
    return companyName;
  }

  public void setCompanyName(String companyName) {
    this.companyName = companyName;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public String getCategory() {
    return category;
  }

  public void setCategory(String category) {
    this.category = category;
  }

  public BigDecimal getPrice() {
    return price;
  }

  public void setPrice(BigDecimal price) {
    this.price = price;
  }

  public BigDecimal getOldPrice() {
    return oldPrice;
  }

  public void setOldPrice(BigDecimal oldPrice) {
    this.oldPrice = oldPrice;
  }

  public String getImage() {
    return image;
  }

  public void setImage(String image) {
    this.image = image;
  }

  public Double getRating() {
    return rating;
  }

  public void setRating(Double rating) {
    this.rating = rating;
  }

  public String getWarranty() {
    return warranty;
  }

  public void setWarranty(String warranty) {
    this.warranty = warranty;
  }

  public String getDescriptionShort() {
    return descriptionShort;
  }

  public void setDescriptionShort(String descriptionShort) {
    this.descriptionShort = descriptionShort;
  }

  public int getStockQuantity() {
    return stockQuantity;
  }

  public void setStockQuantity(int stockQuantity) {
    this.stockQuantity = stockQuantity;
  }

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean active) {
    this.active = active;
  }

  @JsonIgnore
  public Long getVersion() {
    return version;
  }

  public Seller getSeller() {
    return seller;
  }

  public void setSeller(Seller seller) {
    this.seller = seller;
  }

  public java.util.List<Comment> getComments() {
    return comments;
  }

  public void setComments(java.util.List<Comment> comments) {
    this.comments = comments;
  }
}
