package com.shopora.catalog.product;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
  private static final Logger log = LoggerFactory.getLogger(ProductController.class);


  private final ProductRepository repo;

  public ProductController(ProductRepository repo) {
    this.repo = repo;
    log.info("ProductController initialized");
  }

  @GetMapping
  public PageResponse<Product> list(
      @RequestParam(required = false) String q,
      @RequestParam(required = false) String category,
      @RequestParam(required = false) String sortBy,
      @RequestParam(required = false, defaultValue = "asc") String order,
      @RequestParam(required = false) Double minRating,
      @RequestParam(required = false) BigDecimal minPrice,
      @RequestParam(required = false) BigDecimal maxPrice,
      @PageableDefault(page = 0, size = 6) Pageable pageable) {

    log.debug("ProductController.list called q={} category={} sortBy={} order={} minRating={} minPrice={} maxPrice={} page={} size={}",
        q, category, sortBy, order, minRating, minPrice, maxPrice, pageable.getPageNumber(), pageable.getPageSize());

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

    Page<Product> page = repo.findAll(spec, pageableWithSort);
    log.info("ProductController.list completed totalElements={} page={} size={}",
        page.getTotalElements(), pageable.getPageNumber(), pageable.getPageSize());

    return new PageResponse<>(
        page.getContent(),
        (int) page.getTotalElements(),
        page.getTotalPages(),
        page.getNumber(),
        page.getSize(),
        page.isFirst(),
        page.isLast(),
        page.isEmpty());
  }

  @PostMapping("/{id}/reserve")
  @ResponseStatus(HttpStatus.OK)
  public Product reserveStock(
      @PathVariable Long id, @RequestParam int quantity) {

    log.info("ProductController.reserveStock called productId={} quantity={}", id, quantity);

    Product product =
        repo.findById(id).orElseThrow(() -> {
          log.warn("ProductController.reserveStock rejected: product not found productId={}", id);
          return new ProductNotFoundException(id);
        });

    if (!product.isActive()) {
      log.warn("ProductController.reserveStock rejected: product unavailable productId={}", id);
      throw new ResponseStatusException(
          HttpStatus.UNPROCESSABLE_CONTENT, "Product is unavailable");
    }

    if (product.getStockQuantity() < quantity) {
      log.warn("ProductController.reserveStock rejected: insufficient stock productId={} requested={} available={}",
          id, quantity, product.getStockQuantity());
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Insufficient stock for product: " + id);
    }

    product.setStockQuantity(product.getStockQuantity() - quantity);
    Product saved = repo.save(product);
    log.info("ProductController.reserveStock completed productId={} quantity={} remainingStock={}",
        id, quantity, saved.getStockQuantity());
    return saved;
  }

  @PostMapping("/{id}/restore")
  @ResponseStatus(HttpStatus.OK)
  public Product restoreStock(
      @PathVariable Long id, @RequestParam int quantity) {

    log.info("ProductController.restoreStock called productId={} quantity={}", id, quantity);

    Product product =
        repo.findById(id).orElseThrow(() -> {
          log.warn("ProductController.restoreStock rejected: product not found productId={}", id);
          return new ProductNotFoundException(id);
        });

    product.setStockQuantity(product.getStockQuantity() + quantity);
    Product saved = repo.save(product);
    log.info("ProductController.restoreStock completed productId={} quantity={} remainingStock={}",
        id, quantity, saved.getStockQuantity());
    return saved;
  }

  @GetMapping("/lookup")
  public List<Product> lookupByIds(@RequestParam List<Long> ids) {
    log.debug("ProductController.lookupByIds called ids={}", ids);

    if (ids == null || ids.isEmpty() || ids.size() > 100) {
      log.warn("ProductController.lookupByIds rejected: invalid id count count={}",
          ids == null ? 0 : ids.size());
      throw new org.springframework.web.server.ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "Provide between 1 and 100 product IDs");
    }

    List<Product> products = repo.findByIdInAndActiveTrue(ids);
    log.info("ProductController.lookupByIds completed requested={} found={}", ids.size(), products.size());
    return products;
  }

  @GetMapping("/{id}")
  public Product get(@PathVariable Long id) {
    log.debug("ProductController.get called productId={}", id);

    Product product =
        repo.findById(id).orElseThrow(() -> {
          log.warn("ProductController.get rejected: product not found productId={}", id);
          return new ProductNotFoundException(id);
        });

    if (!product.isActive()) {
      log.warn("ProductController.get rejected: product unavailable productId={}", id);
      throw new org.springframework.web.server.ResponseStatusException(
          HttpStatus.NOT_FOUND,
          "Product is unavailable");
    }

    log.info("ProductController.get completed productId={} active={}", id, product.isActive());
    return product;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public Product create(@Valid @RequestBody Product product) {
    log.info("ProductController.create called sku={} name={} category={}",
        product.getSku(), product.getName(), product.getCategory());
    Product saved = repo.save(product);
    log.info("ProductController.create completed productId={} sku={}", saved.getId(), saved.getSku());
    return saved;
  }

  @PutMapping("/{id}")
  public Product update(@PathVariable Long id, @Valid @RequestBody Product input) {
    log.info("ProductController.update called productId={}", id);

    Product product =
        repo.findById(id).orElseThrow(() -> {
          log.warn("ProductController.update rejected: product not found productId={}", id);
          return new ProductNotFoundException(id);
        });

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

    Product saved = repo.save(product);
    log.info("ProductController.update completed productId={}", id);
    return saved;
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable Long id) {
    log.info("ProductController.delete called productId={}", id);

    if (!repo.existsById(id)) {
      log.warn("ProductController.delete rejected: product not found productId={}", id);
      throw new ProductNotFoundException(id);
    }

    repo.deleteById(id);
    log.info("ProductController.delete completed productId={}", id);
  }
}