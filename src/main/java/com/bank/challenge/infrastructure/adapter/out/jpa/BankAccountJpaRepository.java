package com.bank.challenge.infrastructure.adapter.out.jpa;

import org.springframework.data.jpa.repository.*;
import java.util.Optional;

public interface BankAccountJpaRepository extends JpaRepository<BankAccountEntity, Long>, JpaSpecificationExecutor<BankAccountEntity> {
  Optional<BankAccountEntity> findByAccountNumber(String accountNumber);
}
