package com.shopora.catalog.product;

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

@RestController
@RequestMapping("/api/products")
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

  @GetMapping("/{productId}/comments/can-review")
  public CanReviewResponse canReview(
      @PathVariable Long productId,
      @RequestHeader(value = "X-User-Id", required = false) String userId) {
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

  @PostMapping("/{productId}/comments")
  @ResponseStatus(HttpStatus.CREATED)
  public Comment addComment(
      @PathVariable Long productId,
      @RequestHeader(value = "X-User-Id", required = false) String userId,
      @Valid @RequestBody CommentRequest request) {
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

  @PutMapping("/{productId}/comments/{commentId}")
  public Comment updateComment(
      @PathVariable Long productId,
      @PathVariable Long commentId,
      @RequestHeader(value = "X-User-Id", required = false) String userId,
      @Valid @RequestBody CommentRequest request) {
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

  @GetMapping("/{productId}/comments")
  public List<Comment> listComments(@PathVariable Long productId) {
    requireProduct(productId);
    return commentRepository.findByProductId(productId);
  }

  @DeleteMapping("/{productId}/comments/{commentId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteComment(
      @PathVariable Long productId,
      @PathVariable Long commentId,
      @RequestHeader(value = "X-User-Id", required = false) String userId) {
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

  public record CommentRequest(
      @NotBlank String userName,
      @NotNull @Min(1) @Max(5) Integer rating,
      @NotBlank String comment) {}

  public record CanReviewResponse(boolean canReview) {}
}
