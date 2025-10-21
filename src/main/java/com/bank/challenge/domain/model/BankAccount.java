package com.bank.challenge.domain.model;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Map;

/**
 * Domain model representing a bank account.
 * <p>
 * This class is immutable and thread-safe.
 * All validation and business rules are handled at the service layer.
 * </p>
 */
@Getter
@ToString
@EqualsAndHashCode(of = "id")
public class BankAccount {

  private final Long id;
  private final String accountNumber;
  private final String holderName;
  private final AccountType type;
  private final BigDecimal balance;
  private final LocalDateTime createdAt;

  private final Map<String, Object> meta;

  public BankAccount(
          Long id,
          String accountNumber,
          String holderName,
          AccountType type,
          BigDecimal balance,
          LocalDateTime createdAt,
          Map<String, Object> meta
  ) {
    this.id = id;
    this.accountNumber = accountNumber;
    this.holderName = holderName;
    this.type = type;
    this.balance = balance;
    this.createdAt = createdAt;
    this.meta = (meta == null || meta.isEmpty())
            ? Collections.emptyMap()
            : Map.copyOf(meta);
  }
}
