package com.shopora.cardvalidation.trace;

import org.slf4j.MDC;

public final class TraceContext {

  private static final String TRACE_ID = "traceId";
  private static final String SPAN_ID = "spanId";
  private static final String CORRELATION_ID = "correlationId";
  private static final String SERVICE_NAME = "serviceName";
  private static final String TRACEPARENT_HEADER = "traceparent";
  private static final String TRACESTATE_HEADER = "tracestate";
  private static final String CORRELATION_ID_HEADER = "x-correlation-id";

  private TraceContext() {}

  public static void begin(String traceparent, String tracestate, String correlationId) {
    String traceId = extractTraceId(traceparent);
    String spanId = extractSpanId(traceparent);
    String cid = correlationId != null ? correlationId : traceId;

    MDC.put(TRACE_ID, traceId != null ? traceId : "N/A");
    MDC.put(SPAN_ID, spanId != null ? spanId : "N/A");
    MDC.put(CORRELATION_ID, cid != null ? cid : "N/A");
  }

  public static void beginWithService(
      String traceparent, String tracestate, String correlationId, String serviceName) {
    begin(traceparent, tracestate, correlationId);
    MDC.put(SERVICE_NAME, serviceName);
  }

  public static void end() {
    MDC.remove(TRACE_ID);
    MDC.remove(SPAN_ID);
    MDC.remove(CORRELATION_ID);
    MDC.remove(SERVICE_NAME);
  }

  public static String currentTraceId() {
    return MDC.get(TRACE_ID);
  }

  public static String currentSpanId() {
    return MDC.get(SPAN_ID);
  }

  public static String currentCorrelationId() {
    return MDC.get(CORRELATION_ID);
  }

  public static String childTraceparent() {
    String traceId = currentTraceId();
    String newSpanId = randomHex(16);
    return "00-" + traceId + "-" + newSpanId + "-01";
  }

  public static String rootTraceparent() {
    String traceId = randomHex(32);
    String spanId = randomHex(16);
    return "00-" + traceId + "-" + spanId + "-01";
  }

  public static String traceparentHeader() {
    return TRACEPARENT_HEADER;
  }

  public static String tracestateHeader() {
    return TRACESTATE_HEADER;
  }

  public static String correlationIdHeader() {
    return CORRELATION_ID_HEADER;
  }

  private static String extractTraceId(String traceparent) {
    if (traceparent == null || traceparent.length() < 55) {
      return null;
    }
    String[] parts = traceparent.split("-");
    return parts.length >= 2 ? parts[1] : null;
  }

  private static String extractSpanId(String traceparent) {
    if (traceparent == null || traceparent.length() < 55) {
      return null;
    }
    String[] parts = traceparent.split("-");
    return parts.length >= 3 ? parts[2] : null;
  }

  private static String randomHex(int length) {
    StringBuilder sb = new StringBuilder(length);
    for (int i = 0; i < length; i++) {
      sb.append(Integer.toHexString((int) (Math.random() * 16)));
    }
    return sb.toString();
  }
}
