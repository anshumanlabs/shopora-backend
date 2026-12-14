package com.shopora.gateway.controller;

import com.shopora.gateway.config.GatewayServiceProperties;
import com.shopora.gateway.trace.TraceContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriComponentsBuilder;
import reactor.core.publisher.Mono;

@Tag(
    name = "API Gateway",
    description = "Reverse proxy endpoint routing requests to downstream microservices")
@RestController
@RequestMapping(value = "/api", produces = MediaType.APPLICATION_JSON_VALUE)
public class GatewayController {
  private static final Logger log = LoggerFactory.getLogger(GatewayController.class);

  private final WebClient webClient;
  private final GatewayServiceProperties services;

  private static final Pattern PUBLIC_PRODUCTS =
      Pattern.compile("^/api/products(?:/\\d+(?:/comments)?)?$");

  public GatewayController(WebClient.Builder webClientBuilder, GatewayServiceProperties services) {
    this.webClient = webClientBuilder.build();
    this.services = services;
    log.info("GatewayController initialized");
  }

  @Operation(
      summary = "Proxy request to downstream service",
      description =
          "Reverse-proxies any HTTP method to the appropriate backend service based on path. "
              + "Public endpoints (product listings, auth) require no authentication; all others require "
              + "a valid Bearer token. Trace context headers are propagated end-to-end.")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Request proxied successfully"),
    @ApiResponse(responseCode = "401", description = "Missing or invalid Authorization header"),
    @ApiResponse(responseCode = "404", description = "No backend service for path"),
    @ApiResponse(responseCode = "502", description = "Downstream service error")
  })
  @RequestMapping(
      value = "/**",
      method = {
        RequestMethod.GET,
        RequestMethod.POST,
        RequestMethod.PUT,
        RequestMethod.PATCH,
        RequestMethod.DELETE,
        RequestMethod.OPTIONS,
        RequestMethod.HEAD
      })
  public Mono<ResponseEntity<byte[]>> proxy(
      @Parameter(
              in = ParameterIn.QUERY,
              name = "query",
              description = "Original query string forwarded to backend")
          ServerHttpRequest request) {
    String path = request.getURI().getPath();
    String method = request.getMethod() != null ? request.getMethod().name() : "UNKNOWN";

    String incomingTraceparent = request.getHeaders().getFirst(TraceContext.traceparentHeader());
    String incomingTracestate = request.getHeaders().getFirst(TraceContext.tracestateHeader());
    String incomingCorrelationId =
        request.getHeaders().getFirst(TraceContext.correlationIdHeader());

    String traceparent =
        incomingTraceparent != null ? incomingTraceparent : TraceContext.rootTraceparent();
    String tracestate = incomingTracestate != null ? incomingTracestate : "";
    String correlationId =
        incomingCorrelationId != null
            ? incomingCorrelationId
            : TraceContext.extractTraceId(traceparent);

    TraceContext.beginWithService(traceparent, tracestate, correlationId, "api-gateway");

    log.info("GatewayController called method={} path={}", method, path);

    return processRequest(request, path, traceparent, tracestate, correlationId)
        .doFinally(signalType -> TraceContext.end());
  }

  private Mono<ResponseEntity<byte[]>> processRequest(
      ServerHttpRequest request,
      String path,
      String traceparent,
      String tracestate,
      String correlationId) {
    if (request.getMethod() == HttpMethod.OPTIONS) {
      log.debug("GatewayController handling OPTIONS preflight path={}", path);
      return forwardRequest(request, path, null, traceparent, tracestate, correlationId);
    }

    if (path.startsWith("/api/v1/auth/register")
        || path.startsWith("/api/v1/auth/login")
        || path.startsWith("/api/v1/auth/public-key")
        || path.startsWith("/api/v1/auth/validate")
        || path.startsWith("/api/v1/auth/refresh")
        || path.startsWith("/api/v1/auth/forgot-password")
        || path.startsWith("/api/v1/auth/reset-password")) {
      log.debug("GatewayController public auth endpoint path={}", path);
      return forwardRequest(request, path, null, traceparent, tracestate, correlationId);
    }

    if (isPublicEndpoint(path, request.getMethod())) {
      log.debug("GatewayController public product endpoint path={}", path);
      return forwardRequest(request, path, null, traceparent, tracestate, correlationId);
    }

    String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      log.warn("GatewayController rejected: missing or invalid Authorization header path={}", path);
      return Mono.just(
          ResponseEntity.status(401)
              .body("Missing or invalid Authorization header".getBytes(StandardCharsets.UTF_8)));
    }

    String token = authHeader.substring(7);

    return validateToken(token, traceparent, tracestate, correlationId)
        .flatMap(
            validation -> {
              if (!Boolean.TRUE.equals(validation.valid())) {
                log.warn("GatewayController rejected: invalid or expired token path={}", path);
                return Mono.just(
                    ResponseEntity.status(401)
                        .body("Invalid or expired token".getBytes(StandardCharsets.UTF_8)));
              }

              log.debug(
                  "GatewayController token validated path={} userId={}", path, validation.userId());
              if (path.startsWith("/api/products")
                  && request.getMethod() != HttpMethod.GET
                  && !"ADMIN".equalsIgnoreCase(validation.role())) {
                log.warn(
                    "GatewayController rejected: customer attempted product mutation path={} role={}",
                    path,
                    validation.role());
                return Mono.just(
                    ResponseEntity.status(403)
                        .body("Administrator role is required".getBytes(StandardCharsets.UTF_8)));
              }
              return forwardRequest(
                  request, path, validation, traceparent, tracestate, correlationId);
            })
        .onErrorResume(
            ex -> {
              log.error(
                  "GatewayController token validation failed path={} error={}",
                  path,
                  ex.getMessage(),
                  ex);
              return Mono.just(
                  ResponseEntity.status(401)
                      .body("Token validation failed".getBytes(StandardCharsets.UTF_8)));
            });
  }

  private boolean isPublicEndpoint(String path, HttpMethod method) {
    return method == HttpMethod.GET && PUBLIC_PRODUCTS.matcher(path).matches();
  }

  private Mono<ResponseEntity<byte[]>> forwardRequest(
      ServerHttpRequest request,
      String path,
      TokenValidation validation,
      String traceparent,
      String tracestate,
      String correlationId) {

    String base = baseUrlFor(path);

    if (base == null) {
      log.warn("GatewayController.forwardRequest: no backend for path={}", path);
      return Mono.just(ResponseEntity.notFound().build());
    }

    log.debug("GatewayController.forwardRequest forwarding path={} to base={}", path, base);

    URI targetUri =
        UriComponentsBuilder.fromUriString(base)
            .path(path)
            .query(request.getURI().getQuery() == null ? "" : request.getURI().getQuery())
            .build(true)
            .toUri();

    HttpHeaders headers = new HttpHeaders();

    request
        .getHeaders()
        .forEach(
            (name, values) -> {
              if (isHopByHop(name) || isTrustedOnlyHeader(name)) {
                return;
              }

              values.forEach(value -> headers.add(name, value));
            });

    String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
    if (authHeader != null) {
      headers.set(HttpHeaders.AUTHORIZATION, authHeader);
    }

    headers.set(TraceContext.traceparentHeader(), traceparent);
    headers.set(TraceContext.tracestateHeader(), tracestate);
    headers.set(TraceContext.correlationIdHeader(), correlationId);

    if (validation != null) {
      headers.set("X-User-Id", validation.userId());
      headers.set("X-User-Role", validation.role());
      headers.set("X-User-Email", validation.email());
    }

    return DataBufferUtils.join(request.getBody())
        .map(
            dataBuffer -> {
              byte[] bytes = new byte[dataBuffer.readableByteCount()];
              dataBuffer.read(bytes);
              DataBufferUtils.release(dataBuffer);
              return bytes;
            })
        .defaultIfEmpty(new byte[0])
        .flatMap(
            body ->
                webClient
                    .method(request.getMethod())
                    .uri(targetUri)
                    .headers(outgoing -> outgoing.addAll(headers))
                    .bodyValue(body)
                    .exchangeToMono(this::forwardResponse))
        .onErrorResume(
            ex -> {
              log.error(
                  "GatewayController.forwardRequest backend error path={} base={} error={}",
                  path,
                  base,
                  ex.getMessage(),
                  ex);
              return Mono.just(
                  ResponseEntity.status(502)
                      .body(
                          ("Gateway error: " + ex.getMessage()).getBytes(StandardCharsets.UTF_8)));
            });
  }

  private Mono<TokenValidation> validateToken(
      String token, String traceparent, String tracestate, String correlationId) {
    log.debug("GatewayController.validateToken calling user service traceparent={}", traceparent);
    return webClient
        .post()
        .uri(services.user() + "/api/v1/auth/validate")
        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
        .header(TraceContext.traceparentHeader(), traceparent)
        .header(TraceContext.tracestateHeader(), tracestate)
        .header(TraceContext.correlationIdHeader(), correlationId)
        .exchangeToMono(
            response -> {
              if (response.statusCode().is2xxSuccessful()) {
                return response
                    .bodyToMono(AuthValidationResponse.class)
                    .map(
                        result ->
                            new TokenValidation(
                                result.valid(), result.userId(), result.email(), result.role()));
              }

              log.warn(
                  "GatewayController.validateToken user service returned status={}",
                  response.statusCode());
              return Mono.just(new TokenValidation(false, null, null, null));
            });
  }

  private Mono<ResponseEntity<byte[]>> forwardResponse(ClientResponse response) {
    HttpStatusCode statusCode = response.statusCode();
    log.debug("GatewayController.forwardResponse downstream status={}", statusCode);
    HttpHeaders headers = new HttpHeaders();

    response
        .headers()
        .asHttpHeaders()
        .forEach((name, values) -> values.forEach(value -> headers.add(name, value)));

    headers.remove(HttpHeaders.CONTENT_LENGTH);
    headers.remove(HttpHeaders.TRANSFER_ENCODING);

    return response
        .bodyToMono(byte[].class)
        .defaultIfEmpty(new byte[0])
        .map(
            body ->
                ResponseEntity.status(statusCode)
                    .headers(headers)
                    .contentType(contentType(headers.getContentType()))
                    .body(body));
  }

  private String baseUrlFor(String path) {
    if (path.startsWith("/api/products")) {
      return services.productCatalog();
    }

    if (path.startsWith("/api/v1/auth")
        || path.startsWith("/api/users")
        || path.startsWith("/api/addresses")) {
      return services.user();
    }

    if (path.startsWith("/api/orders")
        || path.startsWith("/api/cart")
        || path.startsWith("/api/wishlist")) {
      return services.order();
    }

    if (path.startsWith("/api/payments")) {
      return services.payment();
    }

    if (path.startsWith("/api/cards")) {
      return services.cardValidation();
    }

    return null;
  }

  private boolean isTrustedOnlyHeader(String name) {
    return switch (name.toLowerCase()) {
      case "x-user-id", "x-user-role", "x-user-email", "x-internal-secret" -> true;
      default -> false;
    };
  }

  private boolean isHopByHop(String name) {
    return switch (name.toLowerCase()) {
      case "connection",
          "keep-alive",
          "proxy-authenticate",
          "proxy-authorization",
          "te",
          "trailers",
          "transfer-encoding",
          "upgrade" ->
          true;
      default -> false;
    };
  }

  private MediaType contentType(MediaType mediaType) {
    return mediaType == null ? MediaType.APPLICATION_JSON : mediaType;
  }

  private record TokenValidation(boolean valid, String userId, String email, String role) {}

  private record AuthValidationResponse(boolean valid, String userId, String email, String role) {}
}
