package com.shopora.catalog.product;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.persistence.criteria.Predicate;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/products")
public class ProductController {

  private final ProductRepository repo;

  public ProductController(ProductRepository repo) {
    this.repo = repo;
  }

  @GetMapping
  public Page<Product> list(
      @RequestParam(required = false) String q,
      @RequestParam(required = false) String category,
      @RequestParam(required = false) String sortBy,
      @RequestParam(required = false, defaultValue = "asc") String order,
      @RequestParam(required = false) Double minRating,
      @RequestParam(required = false) BigDecimal minPrice,
      @RequestParam(required = false) BigDecimal maxPrice,
      @PageableDefault(page = 0, size = 6) Pageable pageable) {

    Specification<Product> spec =
        (root, query, cb) -> {
          List<Predicate> predicates = new ArrayList<>();

          predicates.add(cb.isTrue(root.get("active")));

          if (q != null && !q.isBlank()) {
            String like = "%" + q.toLowerCase() + "%";
            predicates.add(
                cb.or(
                    cb.like(cb.lower(root.get("name")), like),
                    cb.like(cb.lower(root.get("description")), like),
                    cb.like(cb.lower(root.get("sku")), like)));
          }

          if (category != null && !category.isBlank()
              && !"all".equalsIgnoreCase(category)) {
            predicates.add(cb.equal(root.get("category"), category));
          }

          if (minRating != null && minRating > 0) {
            predicates.add(cb.ge(root.get("rating"), minRating));
          }

          if (minPrice != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("price"), minPrice));
          }

          if (maxPrice != null && maxPrice.signum() > 0) {
            predicates.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
          }

          return cb.and(predicates.toArray(new Predicate[0]));
        };

    Sort.Direction direction =
        "desc".equalsIgnoreCase(order) ? Sort.Direction.DESC : Sort.Direction.ASC;

    String safeSortField =
        switch (sortBy == null ? "id" : sortBy) {
          case "price" -> "price";
          case "rating" -> "rating";
          case "name" -> "name";
          default -> "id";
        };

    Pageable pageableWithSort =
        PageRequest.of(
            pageable.getPageNumber(),
            Math.min(pageable.getPageSize(), 100),
            Sort.by(direction, safeSortField));

    return repo.findAll(spec, pageableWithSort);
  }

  @PostMapping("/{id}/reserve")
  @ResponseStatus(HttpStatus.OK)
  public Product reserveStock(
      @PathVariable Long id, @RequestParam int quantity) {

    Product product =
        repo.findById(id).orElseThrow(() -> new ProductNotFoundException(id));

    if (!product.isActive()) {
      throw new ResponseStatusException(
          HttpStatus.UNPROCESSABLE_CONTENT, "Product is unavailable");
    }

    if (product.getStockQuantity() < quantity) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Insufficient stock for product: " + id);
    }

    product.setStockQuantity(product.getStockQuantity() - quantity);
    return repo.save(product);
  }

  @PostMapping("/{id}/restore")
  @ResponseStatus(HttpStatus.OK)
  public Product restoreStock(
      @PathVariable Long id, @RequestParam int quantity) {

    Product product =
        repo.findById(id).orElseThrow(() -> new ProductNotFoundException(id));

    product.setStockQuantity(product.getStockQuantity() + quantity);
    return repo.save(product);
  }

  @GetMapping("/lookup")
  public List<Product> lookupByIds(@RequestParam List<Long> ids) {
    if (ids == null || ids.isEmpty() || ids.size() > 100) {
      throw new org.springframework.web.server.ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "Provide between 1 and 100 product IDs");
    }

    return repo.findByIdInAndActiveTrue(ids);
  }

  @GetMapping("/{id}")
  public Product get(@PathVariable Long id) {
    Product product =
        repo.findById(id).orElseThrow(() -> new ProductNotFoundException(id));

    if (!product.isActive()) {
      throw new org.springframework.web.server.ResponseStatusException(
          HttpStatus.NOT_FOUND,
          "Product is unavailable");
    }

    return product;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public Product create(@Valid @RequestBody Product product) {
    return repo.save(product);
  }

  @PutMapping("/{id}")
  public Product update(@PathVariable Long id, @Valid @RequestBody Product input) {
    Product product =
        repo.findById(id).orElseThrow(() -> new ProductNotFoundException(id));

    product.setName(input.getName());
    product.setSku(input.getSku());
    product.setCompanyName(input.getCompanyName());
    product.setDescription(input.getDescription());
    product.setCategory(input.getCategory());
    product.setPrice(input.getPrice());
    product.setOldPrice(input.getOldPrice());
    product.setImage(input.getImage());
    product.setRating(input.getRating());
    product.setWarranty(input.getWarranty());
    product.setDescriptionShort(input.getDescriptionShort());
    product.setStockQuantity(input.getStockQuantity());
    product.setActive(input.isActive());

    return repo.save(product);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable Long id) {
    if (!repo.existsById(id)) {
      throw new ProductNotFoundException(id);
    }

    repo.deleteById(id);
  }
}