package com.bank.challenge.domain.service;

import com.bank.challenge.domain.model.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;

public interface BankAccountService {
  List<BankAccount> findAll();
  Page<BankAccount> list(Pageable pageable);
  Page<BankAccount> search(String holder, AccountType type, Pageable pageable);
  BankAccount findById(Long id);
  BankAccount create(BankAccount account);
  BankAccount update(Long id, BankAccount account);
  void delete(Long id);
  BankAccount deposit(Long id, BigDecimal amount);
  BankAccount withdraw(Long id, BigDecimal amount);
  void transfer(Long fromId, Long toId, BigDecimal amount);
}
