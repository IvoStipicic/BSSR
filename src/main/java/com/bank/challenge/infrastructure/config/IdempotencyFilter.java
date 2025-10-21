package com.bank.challenge.infrastructure.config;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Component
@Order(1)
public class IdempotencyFilter extends OncePerRequestFilter {

  private static final String HEADER_IDEMPOTENCY_KEY = "Idempotency-Key";
  private static final String HEADER_IDEMPOTENCY_REPLAY = "Idempotency-Replay";
  private static final String TARGET_PATH_PREFIX = "/api/accounts";
  private static final Duration ENTRY_TTL = Duration.ofMinutes(10);

  private final Cache<String, ResponseMeta> cache = Caffeine.newBuilder()
          .expireAfterWrite(ENTRY_TTL)
          .maximumSize(10_000)
          .build();

  @Override
  protected void doFilterInternal(
          HttpServletRequest request,
          HttpServletResponse response,
          FilterChain chain
  ) throws ServletException, IOException {

    if (!"POST".equalsIgnoreCase(request.getMethod()) || !request.getRequestURI().startsWith(TARGET_PATH_PREFIX)) {
      chain.doFilter(request, response);
      return;
    }

    final String key = Optional.ofNullable(request.getHeader(HEADER_IDEMPOTENCY_KEY))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .orElse(null);

    if (key == null) {
      log.debug("IdempotencyFilter: no {} provided, passing through", HEADER_IDEMPOTENCY_KEY);
      chain.doFilter(request, response);
      return;
    }

    ResponseMeta cached = cache.getIfPresent(key);
    if (cached != null) {
      log.info("IdempotencyFilter: replay detected for key={}, returning cached status={}", key, cached.status);
      response.setHeader(HEADER_IDEMPOTENCY_REPLAY, "true");
      if (cached.location != null) {
        response.setHeader(HttpHeaders.LOCATION, cached.location);
      }
      response.setStatus(cached.status);
      return;
    }

    chain.doFilter(request, response);

    int status = response.getStatus();
    if (status == HttpServletResponse.SC_CREATED || status == HttpServletResponse.SC_OK || status == HttpServletResponse.SC_ACCEPTED) {
      String location = response.getHeader(HttpHeaders.LOCATION);
      cache.put(key, new ResponseMeta(status, location));
      log.info("IdempotencyFilter: stored key={} with status={} location={}", key, status, location);
    } else {
      log.debug("IdempotencyFilter: not caching key={} due to status={}", key, status);
    }
  }

  @Value
  private static class ResponseMeta {
    int status;
    String location;

    ResponseMeta(int status, String location) {
      this.status = status;
      this.location = (location == null || location.isBlank()) ? null : location;
    }

    @Override
    public boolean equals(Object o) {
      if (this == o) return true;
      if (!(o instanceof ResponseMeta that)) return false;
      return status == that.status && Objects.equals(location, that.location);
    }

    @Override
    public int hashCode() {
      return Objects.hash(status, location);
    }
  }
}
