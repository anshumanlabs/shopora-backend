package com.shopora.user.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shopora.user.dto.RefreshTokenResponse;
import com.shopora.user.exception.GlobalExceptionHandler;
import com.shopora.user.security.PasswordEncryptionService;
import com.shopora.user.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class AuthControllerTest {

  private AuthService authService;
  private PasswordEncryptionService passwordEncryptionService;
  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    authService = org.mockito.Mockito.mock(AuthService.class);
    passwordEncryptionService = org.mockito.Mockito.mock(PasswordEncryptionService.class);
    mockMvc =
        MockMvcBuilders.standaloneSetup(new AuthController(authService, passwordEncryptionService))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
  }

  @Test
  void refreshReadsTokenFromJsonRequestBody() throws Exception {
    String refreshToken = "valid-refresh-token";
    when(authService.refreshToken(refreshToken))
        .thenReturn(new RefreshTokenResponse("access", "rotated-refresh", "Bearer", 300, 86400));

    mockMvc
        .perform(
            post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
        .andExpect(status().isOk());

    verify(authService).refreshToken(refreshToken);
  }
}
