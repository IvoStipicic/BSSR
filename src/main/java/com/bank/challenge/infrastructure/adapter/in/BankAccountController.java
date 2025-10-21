package com.bank.challenge.infrastructure.adapter.in;

import com.bank.challenge.domain.model.AccountType;
import com.bank.challenge.domain.model.BankAccount;
import com.bank.challenge.domain.service.BankAccountService;
import com.bank.challenge.infrastructure.adapter.in.dto.BankAccountRequest;
import com.bank.challenge.infrastructure.adapter.in.dto.BankAccountResponse;
import com.bank.challenge.infrastructure.adapter.in.dto.ValidationGroups;
import com.bank.challenge.infrastructure.adapter.in.mapper.BankAccountDtoMapper;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@Validated
@RestController
@RequestMapping(value = "/api/accounts", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class BankAccountController {

  private final BankAccountService service;
  private final BankAccountDtoMapper mapper;
  private final RestTemplate restTemplate;

  @Value("${app.internal-base-url:http://localhost:8080}")
  private String internalBaseUrl;


  @GetMapping
  public Page<BankAccountResponse> list(
          @RequestParam(required = false) String holder,
          @RequestParam(required = false) AccountType type,
          Pageable pageable
  ) {
    log.info("HTTP GET /api/accounts holder='{}' type='{}' page={} size={}",
            holder, type, pageable.getPageNumber(), pageable.getPageSize());

    return service.search(holder, type, pageable)
            .map(mapper::toResponse);
  }

  @GetMapping("/all")
  public List<BankAccountResponse> all() {
    log.info("HTTP GET /api/accounts/all");
    return service.findAll().stream()
            .map(mapper::toResponse)
            .toList();
  }

  @GetMapping("/{id}")
  public BankAccountResponse getById(@PathVariable @Positive Long id) {
    log.info("HTTP GET /api/accounts/{}", id);
    return mapper.toResponse(service.findById(id));
  }


  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<BankAccountResponse> create(
          @Validated(ValidationGroups.Create.class) @RequestBody BankAccountRequest req
  ) {
    log.info("HTTP POST /api/accounts (create) accountNumber={}", req.accountNumber());
    BankAccount created = service.create(mapper.toDomain(req));
    return ResponseEntity
            .status(201)
            .body(mapper.toResponse(created));
  }

  @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
  public BankAccountResponse update(
          @PathVariable @Positive Long id,
          @Validated(ValidationGroups.Update.class) @RequestBody BankAccountRequest req
  ) {
    log.info("HTTP PUT /api/accounts/{}", id);
    BankAccount updated = service.update(id, mapper.toDomain(id, req));
    return mapper.toResponse(updated);
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable @Positive Long id) {
    log.info("HTTP DELETE /api/accounts/{}", id);
    service.delete(id);
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/{id}/deposit")
  public BankAccountResponse deposit(
          @PathVariable @Positive Long id,
          @RequestParam @DecimalMin(value = "0.01", inclusive = true) BigDecimal amount
  ) {
    log.info("HTTP POST /api/accounts/{}/deposit amount={}", id, amount);
    return mapper.toResponse(service.deposit(id, amount));
  }

  @PostMapping("/{id}/withdraw")
  public BankAccountResponse withdraw(
          @PathVariable @Positive Long id,
          @RequestParam @DecimalMin(value = "0.01", inclusive = true) BigDecimal amount
  ) {
    log.info("HTTP POST /api/accounts/{}/withdraw amount={}", id, amount);
    return mapper.toResponse(service.withdraw(id, amount));
  }

  @PostMapping("/transfer")
  public ResponseEntity<Void> transfer(
          @RequestParam @Positive Long fromId,
          @RequestParam @Positive Long toId,
          @RequestParam @DecimalMin(value = "0.01", inclusive = true) BigDecimal amount
  ) {
    log.info("HTTP POST /api/accounts/transfer from={} to={} amount={}", fromId, toId, amount);
    service.transfer(fromId, toId, amount);
    return ResponseEntity.accepted().build();
  }

  @CircuitBreaker(name = "internalProxy", fallbackMethod = "fallback")
  @Retry(name = "internalProxy")
  @GetMapping("/proxy/{id}")
  public ResponseEntity<BankAccountResponse> proxy(@PathVariable @Min(1) Long id) {
    String url = UriComponentsBuilder.fromHttpUrl(internalBaseUrl)
            .path("/api/accounts/{id}")
            .build(id)
            .toString();

    log.info("HTTP GET /api/accounts/proxy/{} -> {}", id, url);

    BankAccountResponse body = restTemplate.getForObject(url, BankAccountResponse.class);
    return ResponseEntity.ok(body);
  }

  @SuppressWarnings("unused")
  public ResponseEntity<BankAccountResponse> fallback(@Min(1) Long id, Throwable cause) {
    log.warn("Proxy fallback for id={}, cause={}", id, cause.toString());
    return ResponseEntity.status(503).build();
  }
}
