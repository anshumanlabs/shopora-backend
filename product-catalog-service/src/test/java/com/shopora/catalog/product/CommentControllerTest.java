package com.shopora.catalog.product;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shopora.catalog.common.ApiExceptionHandler;
import com.shopora.catalog.controller.CommentController;
import com.shopora.catalog.repository.CommentRepository;
import com.shopora.catalog.repository.ProductRepository;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestClientException;

@ExtendWith(MockitoExtension.class)
class CommentControllerTest {

  private static final Long PRODUCT_ID = 7L;
  private static final Long COMMENT_ID = 11L;
  private static final String USER_ID = "user-1";
  private static final String REQUEST_JSON =
      "{\"userName\":\"Asha\",\"rating\":5,\"comment\":\"Great quality\"}";

  @Mock private ProductRepository productRepository;
  @Mock private CommentRepository commentRepository;
  @Mock private OrderClient orderClient;

  private MockMvc mockMvc;
  private Product product;

  @BeforeEach
  void setUp() {
    CommentController controller =
        new CommentController(productRepository, commentRepository, orderClient);
    mockMvc =
        MockMvcBuilders.standaloneSetup(controller)
            .setControllerAdvice(new ApiExceptionHandler())
            .build();

    product = new Product();
    product.setId(PRODUCT_ID);
  }

  private Comment existingComment(String ownerId) {
    Comment comment = new Comment("Asha", ownerId, 4, "Good quality", LocalDate.of(2026, 1, 1));
    comment.setId(COMMENT_ID);
    comment.setProduct(product);
    return comment;
  }

  private void stubSavedComment() {
    when(commentRepository.save(any(Comment.class)))
        .thenAnswer(
            invocation -> {
              Comment comment = invocation.getArgument(0);
              comment.setId(COMMENT_ID);
              return comment;
            });
  }

  @Test
  void addCommentAppendsWhenPurchaseConfirmed() throws Exception {
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
    when(orderClient.hasPurchased(USER_ID, String.valueOf(PRODUCT_ID))).thenReturn(true);
    stubSavedComment();

    mockMvc
        .perform(
            post("/api/products/{productId}/comments", PRODUCT_ID)
                .header("X-User-Id", USER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(REQUEST_JSON))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(COMMENT_ID))
        .andExpect(jsonPath("$.userId").value(USER_ID))
        .andExpect(jsonPath("$.rating").value(5))
        .andExpect(jsonPath("$.comment").value("Great quality"));

    ArgumentCaptor<Comment> captor = ArgumentCaptor.forClass(Comment.class);
    verify(commentRepository).save(captor.capture());
    assertSame(product, captor.getValue().getProduct());
  }

  @Test
  void addCommentRejectsWhenPurchaseNotConfirmed() throws Exception {
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
    when(orderClient.hasPurchased(USER_ID, String.valueOf(PRODUCT_ID))).thenReturn(false);

    mockMvc
        .perform(
            post("/api/products/{productId}/comments", PRODUCT_ID)
                .header("X-User-Id", USER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(REQUEST_JSON))
        .andExpect(status().isForbidden())
        .andExpect(content().string("You can only comment on products you have purchased"));

    verify(commentRepository, never()).save(any());
  }

  @Test
  void addCommentRequiresAuthentication() throws Exception {
    mockMvc
        .perform(
            post("/api/products/{productId}/comments", PRODUCT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(REQUEST_JSON))
        .andExpect(status().isUnauthorized());

    verify(orderClient, never()).hasPurchased(any(), any());
    verify(commentRepository, never()).save(any());
  }

  @Test
  void addCommentReturnsNotFoundForUnknownProduct() throws Exception {
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.empty());

    mockMvc
        .perform(
            post("/api/products/{productId}/comments", PRODUCT_ID)
                .header("X-User-Id", USER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(REQUEST_JSON))
        .andExpect(status().isNotFound());

    verify(commentRepository, never()).save(any());
  }

  @Test
  void addCommentFailsClosedWhenPurchaseCheckUnavailable() throws Exception {
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
    when(orderClient.hasPurchased(USER_ID, String.valueOf(PRODUCT_ID)))
        .thenThrow(new RestClientException("order-service down"));

    mockMvc
        .perform(
            post("/api/products/{productId}/comments", PRODUCT_ID)
                .header("X-User-Id", USER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(REQUEST_JSON))
        .andExpect(status().isServiceUnavailable());

    verify(commentRepository, never()).save(any());
  }

  @Test
  void canReviewReflectsConfirmedPurchase() throws Exception {
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
    when(orderClient.hasPurchased(USER_ID, String.valueOf(PRODUCT_ID))).thenReturn(true);

    mockMvc
        .perform(
            get("/api/products/{productId}/comments/can-review", PRODUCT_ID)
                .header("X-User-Id", USER_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.canReview").value(true));
  }

  @Test
  void canReviewReturnsFalseWithoutPurchase() throws Exception {
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
    when(orderClient.hasPurchased(USER_ID, String.valueOf(PRODUCT_ID))).thenReturn(false);

    mockMvc
        .perform(
            get("/api/products/{productId}/comments/can-review", PRODUCT_ID)
                .header("X-User-Id", USER_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.canReview").value(false));
  }

  @Test
  void updateCommentUpdatesOwnComment() throws Exception {
    Comment existing = existingComment(USER_ID);
    when(commentRepository.findById(COMMENT_ID)).thenReturn(Optional.of(existing));
    stubSavedComment();

    mockMvc
        .perform(
            put("/api/products/{productId}/comments/{commentId}", PRODUCT_ID, COMMENT_ID)
                .header("X-User-Id", USER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(REQUEST_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.rating").value(5))
        .andExpect(jsonPath("$.comment").value("Great quality"));
  }

  @Test
  void updateCommentRejectsAnotherUsersComment() throws Exception {
    when(commentRepository.findById(COMMENT_ID)).thenReturn(Optional.of(existingComment("user-2")));

    mockMvc
        .perform(
            put("/api/products/{productId}/comments/{commentId}", PRODUCT_ID, COMMENT_ID)
                .header("X-User-Id", USER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(REQUEST_JSON))
        .andExpect(status().isForbidden());

    verify(commentRepository, never()).save(any());
  }

  @Test
  void deleteCommentDeletesOwnComment() throws Exception {
    when(commentRepository.findById(COMMENT_ID)).thenReturn(Optional.of(existingComment(USER_ID)));

    mockMvc
        .perform(
            delete("/api/products/{productId}/comments/{commentId}", PRODUCT_ID, COMMENT_ID)
                .header("X-User-Id", USER_ID))
        .andExpect(status().isNoContent());

    verify(commentRepository).delete(any(Comment.class));
  }

  @Test
  void deleteCommentRejectsAnotherUsersComment() throws Exception {
    when(commentRepository.findById(COMMENT_ID)).thenReturn(Optional.of(existingComment("user-2")));

    mockMvc
        .perform(
            delete("/api/products/{productId}/comments/{commentId}", PRODUCT_ID, COMMENT_ID)
                .header("X-User-Id", USER_ID))
        .andExpect(status().isForbidden());

    verify(commentRepository, never()).delete(any());
  }

  @Test
  void addCommentQueriesPurchaseForAuthenticatedUserAndProduct() throws Exception {
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
    when(orderClient.hasPurchased(eq(USER_ID), eq(String.valueOf(PRODUCT_ID)))).thenReturn(true);
    stubSavedComment();

    mockMvc
        .perform(
            post("/api/products/{productId}/comments", PRODUCT_ID)
                .header("X-User-Id", USER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(REQUEST_JSON))
        .andExpect(status().isCreated());

    verify(orderClient).hasPurchased(USER_ID, String.valueOf(PRODUCT_ID));
  }
}
