package com.bank.challenge.infrastructure.adapter.out;

import com.bank.challenge.domain.model.BankAccount;
import com.bank.challenge.infrastructure.adapter.out.jpa.BankAccountEntity;

import java.util.Collections;
import java.util.List;
import java.util.Objects;


public final class BankAccountMapper {

  private BankAccountMapper() {
    // utility class
  }

  public static BankAccount toDomain(BankAccountEntity entity) {
    if (entity == null) {
      return null;
    }
    return new BankAccount(
            entity.getId(),
            entity.getAccountNumber(),
            entity.getHolderName(),
            entity.getType(),
            entity.getBalance(),
            entity.getCreatedAt(),
            Collections.emptyMap() // domain meta not persisted at this adapter
    );
  }

  public static BankAccountEntity toEntity(BankAccount domain) {
    if (domain == null) {
      return null;
    }
    return BankAccountEntity.builder()
            .id(domain.getId())
            .accountNumber(domain.getAccountNumber())
            .holderName(domain.getHolderName())
            .type(domain.getType())
            .balance(domain.getBalance())
            .createdAt(domain.getCreatedAt())
            // updatedAt/version handled by JPA callbacks/@Version
            .build();
  }

  public static List<BankAccount> toDomainList(List<BankAccountEntity> entities) {
    if (entities == null || entities.isEmpty()) {
      return List.of();
    }
    return entities.stream()
            .filter(Objects::nonNull)
            .map(BankAccountMapper::toDomain)
            .toList();
  }
}
