package com.shopora.catalog.trace;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

public class TraceContextFilter extends OncePerRequestFilter {

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                  FilterChain filterChain) throws ServletException, IOException {

    String traceparent = request.getHeader(TraceContext.traceparentHeader());
    String tracestate = request.getHeader(TraceContext.tracestateHeader());
    String correlationId = request.getHeader(TraceContext.correlationIdHeader());

    TraceContext.beginWithService(traceparent, tracestate, correlationId, "product-catalog-service");

    response.setHeader(TraceContext.traceparentHeader(),
        traceparent != null ? traceparent : TraceContext.rootTraceparent());
    response.setHeader(TraceContext.correlationIdHeader(), TraceContext.currentCorrelationId());

    try {
      filterChain.doFilter(request, response);
    } finally {
      TraceContext.end();
    }
  }
}
