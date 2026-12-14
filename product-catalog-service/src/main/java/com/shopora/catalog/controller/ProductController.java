package com.shopora.catalog.controller;

import com.shopora.catalog.exceptions.ProductNotFoundException;
import com.shopora.catalog.product.PageResponse;
import com.shopora.catalog.product.Product;
import com.shopora.catalog.repository.ProductRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.persistence.criteria.Predicate;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;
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
import org.springframework.web.server.ResponseStatusException;

@Tag(
    name = "Product Catalog",
    description = "Product listing, retrieval, stock reservation/restore, and CRUD operations")
@RestController
@RequestMapping(value = "/api/products", produces = MediaType.APPLICATION_JSON_VALUE)
public class ProductController {
  private static final Logger log = LoggerFactory.getLogger(ProductController.class);

  private final ProductRepository repo;

  public ProductController(ProductRepository repo) {
    this.repo = repo;
    log.info("ProductController initialized");
  }

  @Operation(
      summary = "List products",
      description =
          "Returns a paginated list of active products with optional filtering by "
              + "search query, category, rating, and price range. Supports sorting and pagination.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Paginated product list returned",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = PageResponse.class))),
    @ApiResponse(responseCode = "400", description = "Invalid filter parameters")
  })
  @GetMapping
  public PageResponse<Product> list(
      @Parameter(
              in = ParameterIn.QUERY,
              name = "q",
              description = "Search query (name, description, SKU)")
          @RequestParam(required = false)
          String q,
      @Parameter(in = ParameterIn.QUERY, name = "category", description = "Product category filter")
          @RequestParam(required = false)
          String category,
      @Parameter(
              in = ParameterIn.QUERY,
              name = "sortBy",
              description = "Sort field (id, name, price, rating)")
          @RequestParam(required = false)
          String sortBy,
      @Parameter(
              in = ParameterIn.QUERY,
              name = "order",
              description = "Sort order (asc, desc)",
              example = "asc")
          @RequestParam(required = false, defaultValue = "asc")
          String order,
      @Parameter(in = ParameterIn.QUERY, name = "minRating", description = "Minimum rating filter")
          @RequestParam(required = false)
          Double minRating,
      @Parameter(in = ParameterIn.QUERY, name = "minPrice", description = "Minimum price filter")
          @RequestParam(required = false)
          BigDecimal minPrice,
      @Parameter(in = ParameterIn.QUERY, name = "maxPrice", description = "Maximum price filter")
          @RequestParam(required = false)
          BigDecimal maxPrice,
      @ParameterObject @PageableDefault(page = 0, size = 6) Pageable pageable) {

    log.debug(
        "ProductController.list called q={} category={} sortBy={} order={} minRating={} minPrice={} maxPrice={} page={} size={}",
        q,
        category,
        sortBy,
        order,
        minRating,
        minPrice,
        maxPrice,
        pageable.getPageNumber(),
        pageable.getPageSize());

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

          if (category != null && !category.isBlank() && !"all".equalsIgnoreCase(category)) {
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

          return cb.and(predicates.toArray(Predicate[]::new));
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
    log.info(
        "ProductController.list completed totalElements={} page={} size={}",
        page.getTotalElements(),
        pageable.getPageNumber(),
        pageable.getPageSize());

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

  @Operation(
      summary = "Reserve stock for a product",
      description =
          "Decreases the stock quantity of a product by the requested amount. "
              + "Used when placing an order.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Stock reserved",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = Product.class))),
    @ApiResponse(responseCode = "404", description = "Product not found"),
    @ApiResponse(responseCode = "409", description = "Insufficient stock"),
    @ApiResponse(responseCode = "422", description = "Product unavailable")
  })
  @PostMapping("/{id}/reserve")
  @ResponseStatus(HttpStatus.OK)
  @Transactional
  public Product reserveStock(
      @Parameter(
              in = ParameterIn.PATH,
              name = "id",
              description = "Product ID",
              required = true,
              example = "1")
          @PathVariable
          Long id,
      @Parameter(
              in = ParameterIn.QUERY,
              name = "quantity",
              description = "Quantity to reserve",
              required = true,
              example = "2")
          @RequestParam
          int quantity) {

    log.info("ProductController.reserveStock called productId={} quantity={}", id, quantity);

    if (quantity <= 0) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Quantity must be greater than zero");
    }

    Product product =
        repo.findByIdForUpdate(id)
            .orElseThrow(
                () -> {
                  log.warn(
                      "ProductController.reserveStock rejected: product not found productId={}",
                      id);
                  return new ProductNotFoundException(id);
                });

    if (!product.isActive()) {
      log.warn("ProductController.reserveStock rejected: product unavailable productId={}", id);
      throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, "Product is unavailable");
    }

    if (product.getStockQuantity() < quantity) {
      log.warn(
          "ProductController.reserveStock rejected: insufficient stock productId={} requested={} available={}",
          id,
          quantity,
          product.getStockQuantity());
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Insufficient stock for product: " + id);
    }

    product.setStockQuantity(product.getStockQuantity() - quantity);
    Product saved = repo.save(product);
    log.info(
        "ProductController.reserveStock completed productId={} quantity={} remainingStock={}",
        id,
        quantity,
        saved.getStockQuantity());
    return saved;
  }

  @Operation(
      summary = "Restore stock for a product",
      description =
          "Increases the stock quantity of a product by the requested amount. "
              + "Used when cancelling an order.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Stock restored",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = Product.class))),
    @ApiResponse(responseCode = "404", description = "Product not found")
  })
  @PostMapping("/{id}/restore")
  @ResponseStatus(HttpStatus.OK)
  @Transactional
  public Product restoreStock(
      @Parameter(
              in = ParameterIn.PATH,
              name = "id",
              description = "Product ID",
              required = true,
              example = "1")
          @PathVariable
          Long id,
      @Parameter(
              in = ParameterIn.QUERY,
              name = "quantity",
              description = "Quantity to restore",
              required = true,
              example = "2")
          @RequestParam
          int quantity) {

    log.info("ProductController.restoreStock called productId={} quantity={}", id, quantity);

    if (quantity <= 0) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Quantity must be greater than zero");
    }

    Product product =
        repo.findByIdForUpdate(id)
            .orElseThrow(
                () -> {
                  log.warn(
                      "ProductController.restoreStock rejected: product not found productId={}",
                      id);
                  return new ProductNotFoundException(id);
                });

    product.setStockQuantity(product.getStockQuantity() + quantity);
    Product saved = repo.save(product);
    log.info(
        "ProductController.restoreStock completed productId={} quantity={} remainingStock={}",
        id,
        quantity,
        saved.getStockQuantity());
    return saved;
  }

  @Operation(
      summary = "Lookup products by IDs",
      description =
          "Returns products matching the given IDs (max 100). Used internally by order service.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Products returned",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                array =
                    @io.swagger.v3.oas.annotations.media.ArraySchema(
                        schema = @Schema(implementation = Product.class)))),
    @ApiResponse(responseCode = "400", description = "Invalid ID count")
  })
  @GetMapping("/lookup")
  public List<Product> lookupByIds(
      @Parameter(
              in = ParameterIn.QUERY,
              name = "ids",
              description = "Product IDs (1-100)",
              required = true)
          @RequestParam
          List<Long> ids) {
    log.debug("ProductController.lookupByIds called ids={}", ids);

    if (ids == null || ids.isEmpty() || ids.size() > 100) {
      log.warn(
          "ProductController.lookupByIds rejected: invalid id count count={}",
          ids == null ? 0 : ids.size());
      throw new org.springframework.web.server.ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Provide between 1 and 100 product IDs");
    }

    List<Product> products = repo.findByIdInAndActiveTrue(ids);
    log.info(
        "ProductController.lookupByIds completed requested={} found={}",
        ids.size(),
        products.size());
    return products;
  }

  @Operation(
      summary = "Get a product by ID",
      description = "Returns a single active product by its ID.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Product returned",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = Product.class))),
    @ApiResponse(responseCode = "404", description = "Product not found or unavailable")
  })
  @GetMapping("/{id}")
  public Product get(
      @Parameter(
              in = ParameterIn.PATH,
              name = "id",
              description = "Product ID",
              required = true,
              example = "1")
          @PathVariable
          Long id) {
    log.debug("ProductController.get called productId={}", id);

    Product product =
        repo.findById(id)
            .orElseThrow(
                () -> {
                  log.warn("ProductController.get rejected: product not found productId={}", id);
                  return new ProductNotFoundException(id);
                });

    if (!product.isActive()) {
      log.warn("ProductController.get rejected: product unavailable productId={}", id);
      throw new org.springframework.web.server.ResponseStatusException(
          HttpStatus.NOT_FOUND, "Product is unavailable");
    }

    log.info("ProductController.get completed productId={} active={}", id, product.isActive());
    return product;
  }

  @Operation(summary = "Create a product", description = "Creates a new product in the catalog.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "Product created",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = Product.class))),
    @ApiResponse(responseCode = "400", description = "Validation failed")
  })
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public Product create(
      @Parameter(
              in = ParameterIn.DEFAULT,
              description = "Product to create",
              required = true,
              schema = @Schema(implementation = Product.class))
          @Valid
          @RequestBody
          Product product) {
    log.info(
        "ProductController.create called sku={} name={} category={}",
        product.getSku(),
        product.getName(),
        product.getCategory());
    Product saved = repo.save(product);
    log.info(
        "ProductController.create completed productId={} sku={}", saved.getId(), saved.getSku());
    return saved;
  }

  @Operation(
      summary = "Update a product",
      description = "Updates all fields of an existing product.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Product updated",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = Product.class))),
    @ApiResponse(responseCode = "404", description = "Product not found"),
    @ApiResponse(responseCode = "400", description = "Validation failed")
  })
  @PutMapping("/{id}")
  public Product update(
      @Parameter(
              in = ParameterIn.PATH,
              name = "id",
              description = "Product ID",
              required = true,
              example = "1")
          @PathVariable
          Long id,
      @Parameter(
              in = ParameterIn.DEFAULT,
              description = "Product update data",
              required = true,
              schema = @Schema(implementation = Product.class))
          @Valid
          @RequestBody
          Product input) {
    log.info("ProductController.update called productId={}", id);

    Product product =
        repo.findById(id)
            .orElseThrow(
                () -> {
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

  @Operation(summary = "Delete a product", description = "Deletes a product by ID.")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Product deleted"),
    @ApiResponse(responseCode = "404", description = "Product not found")
  })
  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(
      @Parameter(
              in = ParameterIn.PATH,
              name = "id",
              description = "Product ID",
              required = true,
              example = "1")
          @PathVariable
          Long id) {
    log.info("ProductController.delete called productId={}", id);

    if (!repo.existsById(id)) {
      log.warn("ProductController.delete rejected: product not found productId={}", id);
      throw new ProductNotFoundException(id);
    }

    repo.deleteById(id);
    log.info("ProductController.delete completed productId={}", id);
  }
}
