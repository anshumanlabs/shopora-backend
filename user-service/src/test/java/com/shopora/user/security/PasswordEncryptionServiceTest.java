package com.shopora.user.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class PasswordEncryptionServiceTest {
  private final PasswordEncryptionService service = createService();

  @Test
  void decryptsPasswordEncryptedWithPublishedKey() throws Exception {
    String encrypted = encrypt("test@124");

    assertEquals("test@124", service.decryptPassword(encrypted));
  }

  @Test
  void rejectsInvalidCiphertext() {
    assertThrows(IllegalArgumentException.class, () -> service.decryptPassword("not-ciphertext"));
  }

  @Test
  void requiresConfiguredKeyOutsideLocalProfile() {
    MockEnvironment environment = new MockEnvironment();
    environment.setActiveProfiles("prod");

    assertThrows(IllegalStateException.class, () -> new PasswordEncryptionService("", environment));
  }

  private String encrypt(String password) throws Exception {
    byte[] publicKeyBytes = Base64.getDecoder().decode(service.getPublicKeyBase64());
    var publicKey =
        KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(publicKeyBytes));
    Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
    cipher.init(
        Cipher.ENCRYPT_MODE,
        publicKey,
        new OAEPParameterSpec(
            "SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT));
    return Base64.getEncoder()
        .encodeToString(cipher.doFinal(password.getBytes(StandardCharsets.UTF_8)));
  }

  private static PasswordEncryptionService createService() {
    MockEnvironment environment = new MockEnvironment();
    environment.setDefaultProfiles("local");
    return new PasswordEncryptionService("", environment);
  }
}
