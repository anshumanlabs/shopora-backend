package com.shopora.cardvalidation.api;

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
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.YearMonth;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Card Validation", description = "Card number Luhn and expiry validation operations")
@RestController
@RequestMapping(value = "/api/cards", produces = MediaType.APPLICATION_JSON_VALUE)
public class CardValidationController {
  private static final Logger log = LoggerFactory.getLogger(CardValidationController.class);

  @Operation(
      summary = "Validate a payment card",
      description =
          "Performs Luhn algorithm check and expiry date validation on a card number. "
              + "Returns card brand, validity flags, and a human-readable message. "
              + "This is input validation only, not payment authorization.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Validation result returned",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = ValidationResponse.class))),
    @ApiResponse(responseCode = "400", description = "Invalid request payload")
  })
  @PostMapping("/validate")
  public ValidationResponse validate(
      @Parameter(
              in = ParameterIn.DEFAULT,
              description = "Card validation request",
              required = true,
              schema = @Schema(implementation = ValidationRequest.class))
          @Valid
          @RequestBody
          ValidationRequest request) {

    log.info(
        "CardValidationController.validate called cardNumber={} expiryMonth={} expiryYear={}",
        maskCardNumber(request.cardNumber()),
        request.expiryMonth(),
        request.expiryYear());

    String digits = request.cardNumber().replaceAll("[^0-9]", "");

    if (!digits.matches("\\d{13,19}")) {
      log.warn(
          "CardValidationController.validate rejected: invalid card number length digitsLength={}",
          digits.length());
      return invalidResponse("Card number must contain 13 to 19 digits.");
    }

    boolean numberValid = luhn(digits);
    log.debug("CardValidationController.validate luhn check numberValid={}", numberValid);

    YearMonth expiry = YearMonth.of(request.expiryYear(), request.expiryMonth());

    boolean expiryValid = !expiry.isBefore(YearMonth.now());
    log.debug("CardValidationController.validate expiry check expiryValid={}", expiryValid);

    String brand = brand(digits);
    boolean valid = numberValid && expiryValid;

    log.info(
        "CardValidationController.validate completed valid={} brand={} numberValid={} expiryValid={}",
        valid,
        brand,
        numberValid,
        expiryValid);

    return new ValidationResponse(
        valid,
        brand,
        numberValid,
        expiryValid,
        valid
            ? "Input checks passed; this is not payment authorization."
            : "Card input failed validation.");
  }

  private ValidationResponse invalidResponse(String message) {
    log.debug("CardValidationController.invalidResponse message={}", message);
    return new ValidationResponse(false, "UNKNOWN", false, false, message);
  }

  private boolean luhn(String number) {
    log.debug(
        "CardValidationController.luhn called numberLength={}",
        number == null ? -1 : number.length());
    if (number == null || !number.matches("\\d{13,19}")) {
      return false;
    }

    int sum = 0;
    boolean doubleDigit = false;

    for (int index = number.length() - 1; index >= 0; index--) {
      int digit = number.charAt(index) - '0';

      if (doubleDigit) {
        digit *= 2;

        if (digit > 9) {
          digit -= 9;
        }
      }

      sum += digit;
      doubleDigit = !doubleDigit;
    }

    boolean result = sum % 10 == 0;
    log.debug("CardValidationController.luhn completed result={}", result);
    return result;
  }

  private String brand(String number) {
    log.debug(
        "CardValidationController.brand called prefix={}",
        number == null ? "null" : number.substring(0, Math.min(4, number.length())));
    if (number == null) {
      return "UNKNOWN";
    }

    if (number.startsWith("4")) {
      return "VISA";
    }

    if (number.matches("^(5[1-5]|2[2-7])\\d{14}$") || isMastercardTwoSeries(number)) {
      return "MASTERCARD";
    }

    if (number.startsWith("34") || number.startsWith("37")) {
      return "AMEX";
    }

    if (number.startsWith("6011") || number.startsWith("65")) {
      return "DISCOVER";
    }

    return "UNKNOWN";
  }

  private boolean isMastercardTwoSeries(String number) {
    if (number.length() != 16 || !number.startsWith("2")) {
      return false;
    }

    int prefix = Integer.parseInt(number.substring(0, 4));
    return prefix >= 2221 && prefix <= 2720;
  }

  private String maskCardNumber(String cardNumber) {
    if (cardNumber == null || cardNumber.length() < 4) {
      return "****";
    }
    return "****" + cardNumber.substring(cardNumber.length() - 4);
  }

  @Schema(name = "ValidationRequest", description = "Card validation request payload")
  public record ValidationRequest(
      @Schema(
              description = "Card number (13-19 digits, spaces and dashes allowed)",
              example = "4532-0149-1234-5678",
              requiredMode = Schema.RequiredMode.REQUIRED)
          @NotBlank
          @Size(min = 13, max = 23)
          @Pattern(regexp = "^[0-9 -]+$")
          String cardNumber,
      @Schema(
              description = "Card expiry month (1-12)",
              example = "12",
              requiredMode = Schema.RequiredMode.REQUIRED)
          @Min(1)
          @Max(12)
          int expiryMonth,
      @Schema(
              description = "Card expiry year (2020-2100)",
              example = "2030",
              requiredMode = Schema.RequiredMode.REQUIRED)
          @Min(2020)
          @Max(2100)
          int expiryYear) {}

  @Schema(name = "ValidationResponse", description = "Card validation result")
  public record ValidationResponse(
      @Schema(description = "Whether the card passed all validation checks", example = "true")
          boolean valid,
      @Schema(description = "Detected card brand", example = "VISA") String brand,
      @Schema(description = "Whether the Luhn checksum passed", example = "true")
          boolean numberValid,
      @Schema(description = "Whether the expiry date is valid", example = "true")
          boolean expiryValid,
      @Schema(
              description = "Human-readable validation message",
              example = "Input checks passed; this is not payment authorization.")
          String message) {}
}
