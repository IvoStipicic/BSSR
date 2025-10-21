package com.bank.challenge.infrastructure.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;


@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

  public static final String CORRELATION_HEADER = "X-Correlation-Id";
  public static final String MDC_KEY            = "cid";

  @Override
  protected void doFilterInternal(
          HttpServletRequest request,
          HttpServletResponse response,
          FilterChain chain
  ) throws ServletException, IOException {

    String incoming = Optional.ofNullable(request.getHeader(CORRELATION_HEADER))
            .map(String::trim)
            .orElse(null);

    String correlationId = sanitizeOrGenerate(incoming);

    MDC.put(MDC_KEY, correlationId);
    response.setHeader(CORRELATION_HEADER, correlationId);

    try {
      chain.doFilter(request, response);
    } finally {
      MDC.remove(MDC_KEY);
    }
  }

  private static String sanitizeOrGenerate(String value) {
    if (value == null || value.isBlank()) {
      return UUID.randomUUID().toString();
    }
    try {
      UUID.fromString(value);
      return value;
    } catch (IllegalArgumentException ex) {
      return UUID.randomUUID().toString();
    }
  }


  public static String getCurrentCorrelationId() {
    return MDC.get(MDC_KEY);
  }
}
