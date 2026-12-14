package com.shopora.user.security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Service;

@Service
public class PasswordEncryptionService {
  private static final Logger log = LoggerFactory.getLogger(PasswordEncryptionService.class);
  private static final OAEPParameterSpec OAEP_PARAMETERS =
      new OAEPParameterSpec(
          "SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT);

  private final PrivateKey privateKey;
  private final PublicKey publicKey;

  public PasswordEncryptionService(
      @Value("${app.auth.password-encryption.private-key:}") String configuredPrivateKey,
      Environment environment) {
    if (configuredPrivateKey == null || configuredPrivateKey.isBlank()) {
      if (!environment.acceptsProfiles(Profiles.of("local"))) {
        throw new IllegalStateException(
            "AUTH_PASSWORD_PRIVATE_KEY must be configured outside the local profile.");
      }

      KeyPair keyPair = generateKeyPair();
      privateKey = keyPair.getPrivate();
      publicKey = keyPair.getPublic();
      log.warn(
          "No password encryption key configured; using an ephemeral key for local development.");
      return;
    }

    try {
      byte[] encodedKey = Base64.getDecoder().decode(configuredPrivateKey);
      privateKey =
          KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(encodedKey));
      if (!(privateKey instanceof RSAPrivateCrtKey rsaPrivateKey)) {
        throw new IllegalStateException("AUTH_PASSWORD_PRIVATE_KEY must be an RSA PKCS#8 key.");
      }
      if (rsaPrivateKey.getModulus().bitLength() < 2048) {
        throw new IllegalStateException("AUTH_PASSWORD_PRIVATE_KEY must be at least 2048 bits.");
      }
      publicKey =
          KeyFactory.getInstance("RSA")
              .generatePublic(
                  new RSAPublicKeySpec(
                      rsaPrivateKey.getModulus(), rsaPrivateKey.getPublicExponent()));
    } catch (GeneralSecurityException | IllegalArgumentException exception) {
      throw new IllegalStateException("AUTH_PASSWORD_PRIVATE_KEY is invalid.", exception);
    }
  }

  public String getPublicKeyBase64() {
    return Base64.getEncoder().encodeToString(publicKey.getEncoded());
  }

  public String decryptPassword(String encryptedPassword) {
    try {
      Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
      cipher.init(Cipher.DECRYPT_MODE, privateKey, OAEP_PARAMETERS);
      byte[] decrypted = cipher.doFinal(Base64.getDecoder().decode(encryptedPassword));
      return new String(decrypted, StandardCharsets.UTF_8);
    } catch (GeneralSecurityException | IllegalArgumentException exception) {
      throw new IllegalArgumentException("Invalid encrypted password.", exception);
    }
  }

  private KeyPair generateKeyPair() {
    try {
      KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
      generator.initialize(2048);
      return generator.generateKeyPair();
    } catch (GeneralSecurityException exception) {
      throw new IllegalStateException("Unable to initialize password encryption.", exception);
    }
  }
}
