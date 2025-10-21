package com.bank.challenge.infrastructure.adapter.in.dto;

import com.bank.challenge.domain.model.AccountType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BankAccountResponse(Long id,String accountNumber,String holderName,AccountType type,BigDecimal balance,LocalDateTime createdAt) {}
