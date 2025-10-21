package com.bank.challenge.domain.repository;

import com.bank.challenge.domain.model.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.*;

public interface BankAccountRepositoryPort {
  Optional<BankAccount> findById(Long id);
  Optional<BankAccount> findByAccountNumber(String accountNumber);
  List<BankAccount> findAll();
  Page<BankAccount> findAll(Pageable pageable);
  Page<BankAccount> search(String holderLike, AccountType type, Pageable pageable);
  BankAccount save(BankAccount account);
  void deleteById(Long id);
}
