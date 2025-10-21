package com.bank.challenge;

import com.bank.challenge.application.service.BankAccountServiceImpl;
import com.bank.challenge.domain.exceptions.BankAccountException;
import com.bank.challenge.domain.exceptions.error.BankAccountErrorCode;
import com.bank.challenge.domain.model.AccountType;
import com.bank.challenge.domain.model.BankAccount;
import com.bank.challenge.domain.repository.BankAccountRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BankAccountServiceTest {

  @Mock
  private BankAccountRepositoryPort repository;

  @InjectMocks
  private BankAccountServiceImpl service;

  private BankAccount savings100; // id=1
  private BankAccount checking50; // id=2

  @BeforeEach
  void setUp() {
    savings100 = new BankAccount(
            1L, "ACC-001", "John Doe",
            AccountType.SAVINGS, new BigDecimal("100.00"),
            LocalDateTime.now(), null
    );

    checking50 = new BankAccount(
            2L, "ACC-002", "Jane Doe",
            AccountType.CHECKING, new BigDecimal("50.00"),
            LocalDateTime.now(), null
    );
  }

  @Test
  @DisplayName("create: invalid account number -> ACCOUNT_NUMBER_INVALID")
  void createInvalidAccountNumber() {
    // Arrange
    BankAccount input = new BankAccount(
            null, "BAD", "John",
            AccountType.SAVINGS, new BigDecimal("0.00"),
            null, null
    );

    // Act + Assert
    assertThatThrownBy(() -> service.create(input))
            .isInstanceOf(BankAccountException.class)
            .extracting("errorCode")
            .isEqualTo(BankAccountErrorCode.ACCOUNT_NUMBER_INVALID);
  }

  @Test
  @DisplayName("deposit: negative amount -> AMOUNT_INVALID")
  void depositAmountMustBePositive() {
    // Arrange
    when(repository.findById(1L)).thenReturn(Optional.of(savings100));

    // Act + Assert
    assertThatThrownBy(() -> service.deposit(1L, new BigDecimal("-1")))
            .isInstanceOf(BankAccountException.class)
            .extracting("errorCode")
            .isEqualTo(BankAccountErrorCode.AMOUNT_INVALID);
  }

  @Test
  @DisplayName("withdraw: more than balance -> INSUFFICIENT_FUNDS")
  void withdrawInsufficientFunds() {
    // Arrange
    when(repository.findById(2L)).thenReturn(Optional.of(checking50));

    // Act + Assert
    assertThatThrownBy(() -> service.withdraw(2L, new BigDecimal("60")))
            .isInstanceOf(BankAccountException.class)
            .extracting("errorCode")
            .isEqualTo(BankAccountErrorCode.INSUFFICIENT_FUNDS);
  }

  @Test
  @DisplayName("transfer: happy path -> two saves")
  void transferOk() {
    // Arrange
    when(repository.findById(1L)).thenReturn(Optional.of(savings100));
    when(repository.findById(2L)).thenReturn(Optional.of(checking50));
    when(repository.save(any(BankAccount.class))).thenAnswer(inv -> inv.getArgument(0));

    // Act
    service.transfer(1L, 2L, new BigDecimal("25"));

    // Assert
    verify(repository, times(2)).save(any(BankAccount.class));
  }
}
