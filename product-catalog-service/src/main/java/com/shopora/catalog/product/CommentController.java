package com.shopora.catalog.product;

import java.time.LocalDate;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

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

  @PostMapping("/{productId}/comments")
  @ResponseStatus(HttpStatus.CREATED)
  public Comment addComment(
      @PathVariable Long productId,
      @RequestHeader("X-User-Id") String userId,
      @Valid @RequestBody CommentRequest request) {

    if (userId == null || userId.isBlank()) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
    }

    var product =
        productRepository.findById(productId).orElseThrow(() -> new ProductNotFoundException(productId));

    if (!orderClient.hasPurchased(userId, String.valueOf(productId))) {
      throw new ResponseStatusException(
          HttpStatus.FORBIDDEN,
          "You can only comment on products you have purchased");
    }

    Comment comment =
        new Comment(
            request.userName(),
            userId,
            request.rating(),
            request.comment(),
            LocalDate.now());
    comment.setProduct(product);

    return commentRepository.save(comment);
  }

  @GetMapping("/{productId}/comments")
  public List<Comment> listComments(@PathVariable Long productId) {
    productRepository
        .findById(productId)
        .orElseThrow(() -> new ProductNotFoundException(productId));
    return commentRepository.findByProductId(productId);
  }

  @DeleteMapping("/{productId}/comments/{commentId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteComment(
      @PathVariable Long productId,
      @PathVariable Long commentId,
      @RequestHeader("X-User-Id") String userId) {

    Comment comment =
        commentRepository
            .findById(commentId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found"));

    if (!comment.getProduct().getId().equals(productId)) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found");
    }

    if (!userId.equals(comment.getUserId())) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your comment");
    }

    commentRepository.delete(comment);
  }

  public record CommentRequest(
      @NotBlank String userName, @Min(1) @Max(5) Integer rating, @NotBlank String comment) {}
}
