package com.shopora.catalog.controller;

import com.shopora.catalog.exceptions.ProductNotFoundException;
import com.shopora.catalog.product.*;
import com.shopora.catalog.repository.CommentRepository;
import com.shopora.catalog.repository.ProductRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Tag(name = "Product Reviews", description = "Product comment/review operations (purchase-gated)")
@RestController
@RequestMapping(value = "/api/products", produces = MediaType.APPLICATION_JSON_VALUE)
public class CommentController {
  private static final Logger log = LoggerFactory.getLogger(CommentController.class);

  private final ProductRepository productRepository;
  private final CommentRepository commentRepository;
  private final OrderClient orderClient;

  public CommentController(
      ProductRepository productRepository,
      CommentRepository commentRepository,
      OrderClient orderClient) {

    this.productRepository = productRepository;
    this.commentRepository = commentRepository;
    this.orderClient = orderClient;
  }

  @Operation(
      summary = "Check if user can review a product",
      description =
          "Returns whether the authenticated user has purchased the product and is eligible to review it.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Eligibility result returned",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = CanReviewResponse.class))),
    @ApiResponse(responseCode = "401", description = "Authentication required"),
    @ApiResponse(responseCode = "404", description = "Product not found"),
    @ApiResponse(responseCode = "503", description = "Purchase verification unavailable")
  })
  @GetMapping("/{productId}/comments/can-review")
  public CanReviewResponse canReview(
      @Parameter(
              in = ParameterIn.PATH,
              name = "productId",
              description = "Product ID",
              required = true,
              example = "1")
          @PathVariable
          Long productId,
      @Parameter(
              in = ParameterIn.HEADER,
              name = "X-User-Id",
              description = "Authenticated user ID",
              required = true)
          @RequestHeader(value = "X-User-Id", required = false)
          String userId) {
    String authenticatedUserId = requireUserId(userId);
    requireProduct(productId);

    boolean canReview = hasPurchased(authenticatedUserId, productId);
    log.info(
        "CommentController.canReview completed productId={} userId={} canReview={}",
        productId,
        authenticatedUserId,
        canReview);
    return new CanReviewResponse(canReview);
  }

  @Operation(
      summary = "Add a product comment",
      description =
          "Creates a comment for a product. Only users who have purchased the product can comment.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "Comment created",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = Comment.class))),
    @ApiResponse(responseCode = "401", description = "Authentication required"),
    @ApiResponse(responseCode = "403", description = "User has not purchased this product"),
    @ApiResponse(responseCode = "404", description = "Product not found"),
    @ApiResponse(responseCode = "400", description = "Validation failed"),
    @ApiResponse(responseCode = "503", description = "Purchase verification unavailable")
  })
  @PostMapping("/{productId}/comments")
  @ResponseStatus(HttpStatus.CREATED)
  public Comment addComment(
      @Parameter(
              in = ParameterIn.PATH,
              name = "productId",
              description = "Product ID",
              required = true,
              example = "1")
          @PathVariable
          Long productId,
      @Parameter(
              in = ParameterIn.HEADER,
              name = "X-User-Id",
              description = "Authenticated user ID",
              required = true)
          @RequestHeader(value = "X-User-Id", required = false)
          String userId,
      @Parameter(
              in = ParameterIn.DEFAULT,
              description = "Comment request",
              required = true,
              schema = @Schema(implementation = CommentRequest.class))
          @Valid
          @RequestBody
          CommentRequest request) {
    String authenticatedUserId = requireUserId(userId);
    Product product = requireProduct(productId);

    if (!hasPurchased(authenticatedUserId, productId)) {
      throw new ResponseStatusException(
          HttpStatus.FORBIDDEN, "You can only comment on products you have purchased");
    }

    Comment comment =
        new Comment(
            request.userName().trim(),
            authenticatedUserId,
            request.rating(),
            request.comment().trim(),
            LocalDate.now());
    comment.setProduct(product);

    Comment saved = commentRepository.save(comment);
    log.info(
        "CommentController.addComment completed productId={} commentId={} userId={}",
        productId,
        saved.getId(),
        authenticatedUserId);
    return saved;
  }

  @Operation(
      summary = "Update a product comment",
      description = "Updates an existing comment owned by the authenticated user.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Comment updated",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = Comment.class))),
    @ApiResponse(responseCode = "401", description = "Authentication required"),
    @ApiResponse(responseCode = "403", description = "Not your comment"),
    @ApiResponse(responseCode = "404", description = "Comment not found"),
    @ApiResponse(responseCode = "400", description = "Validation failed")
  })
  @PutMapping("/{productId}/comments/{commentId}")
  public Comment updateComment(
      @Parameter(
              in = ParameterIn.PATH,
              name = "productId",
              description = "Product ID",
              required = true,
              example = "1")
          @PathVariable
          Long productId,
      @Parameter(
              in = ParameterIn.PATH,
              name = "commentId",
              description = "Comment ID",
              required = true,
              example = "1")
          @PathVariable
          Long commentId,
      @Parameter(
              in = ParameterIn.HEADER,
              name = "X-User-Id",
              description = "Authenticated user ID",
              required = true)
          @RequestHeader(value = "X-User-Id", required = false)
          String userId,
      @Parameter(
              in = ParameterIn.DEFAULT,
              description = "Comment update data",
              required = true,
              schema = @Schema(implementation = CommentRequest.class))
          @Valid
          @RequestBody
          CommentRequest request) {
    String authenticatedUserId = requireUserId(userId);
    Comment comment = requireOwnedComment(productId, commentId, authenticatedUserId);

    comment.setUserName(request.userName().trim());
    comment.setRating(request.rating());
    comment.setComment(request.comment().trim());
    comment.setDate(LocalDate.now());

    Comment saved = commentRepository.save(comment);
    log.info(
        "CommentController.updateComment completed productId={} commentId={} userId={}",
        productId,
        commentId,
        authenticatedUserId);
    return saved;
  }

  @Operation(
      summary = "List product comments",
      description = "Returns all comments for a given product.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "List of comments",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                array =
                    @io.swagger.v3.oas.annotations.media.ArraySchema(
                        schema = @Schema(implementation = Comment.class)))),
    @ApiResponse(responseCode = "404", description = "Product not found")
  })
  @GetMapping("/{productId}/comments")
  public List<Comment> listComments(
      @Parameter(
              in = ParameterIn.PATH,
              name = "productId",
              description = "Product ID",
              required = true,
              example = "1")
          @PathVariable
          Long productId) {
    requireProduct(productId);
    return commentRepository.findByProductId(productId);
  }

  @Operation(
      summary = "Delete a product comment",
      description = "Deletes a comment owned by the authenticated user.")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Comment deleted"),
    @ApiResponse(responseCode = "401", description = "Authentication required"),
    @ApiResponse(responseCode = "403", description = "Not your comment"),
    @ApiResponse(responseCode = "404", description = "Comment not found")
  })
  @DeleteMapping("/{productId}/comments/{commentId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteComment(
      @Parameter(
              in = ParameterIn.PATH,
              name = "productId",
              description = "Product ID",
              required = true,
              example = "1")
          @PathVariable
          Long productId,
      @Parameter(
              in = ParameterIn.PATH,
              name = "commentId",
              description = "Comment ID",
              required = true,
              example = "1")
          @PathVariable
          Long commentId,
      @Parameter(
              in = ParameterIn.HEADER,
              name = "X-User-Id",
              description = "Authenticated user ID",
              required = true)
          @RequestHeader(value = "X-User-Id", required = false)
          String userId) {
    String authenticatedUserId = requireUserId(userId);
    Comment comment = requireOwnedComment(productId, commentId, authenticatedUserId);

    commentRepository.delete(comment);
    log.info(
        "CommentController.deleteComment completed productId={} commentId={} userId={}",
        productId,
        commentId,
        authenticatedUserId);
  }

  private String requireUserId(String userId) {
    if (userId == null || userId.isBlank()) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
    }
    return userId;
  }

  private Product requireProduct(Long productId) {
    return productRepository
        .findById(productId)
        .orElseThrow(() -> new ProductNotFoundException(productId));
  }

  private Comment requireOwnedComment(Long productId, Long commentId, String userId) {
    Comment comment =
        commentRepository
            .findById(commentId)
            .orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found"));

    if (comment.getProduct() == null || !productId.equals(comment.getProduct().getId())) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found");
    }

    if (!userId.equals(comment.getUserId())) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your comment");
    }

    return comment;
  }

  private boolean hasPurchased(String userId, Long productId) {
    try {
      return orderClient.hasPurchased(userId, String.valueOf(productId));
    } catch (RestClientException ex) {
      log.error(
          "Purchase verification unavailable productId={} userId={} error={}",
          productId,
          userId,
          ex.getMessage(),
          ex);
      throw new ResponseStatusException(
          HttpStatus.SERVICE_UNAVAILABLE,
          "Purchase verification is temporarily unavailable. Please try again later.");
    }
  }

  @Schema(name = "CommentRequest", description = "Product comment creation/update request")
  public record CommentRequest(
      @Schema(
              description = "User's display name",
              example = "Rahul Sharma",
              requiredMode = Schema.RequiredMode.REQUIRED)
          @NotBlank
          String userName,
      @Schema(
              description = "Rating (1-5)",
              example = "5",
              requiredMode = Schema.RequiredMode.REQUIRED)
          @NotNull
          @Min(1)
          @Max(5)
          Integer rating,
      @Schema(
              description = "Comment text",
              example = "Great product!",
              requiredMode = Schema.RequiredMode.REQUIRED)
          @NotBlank
          String comment) {}

  @Schema(name = "CanReviewResponse", description = "Whether the user can review the product")
  public record CanReviewResponse(
      @Schema(description = "Whether the user can review", example = "true") boolean canReview) {}
}
