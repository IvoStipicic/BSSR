package com.bank.challenge.application.service;

import com.bank.challenge.domain.exceptions.BankAccountException;
import com.bank.challenge.domain.exceptions.error.BankAccountErrorCode;
import com.bank.challenge.domain.model.AccountType;
import com.bank.challenge.domain.model.BankAccount;
import com.bank.challenge.domain.repository.BankAccountRepositoryPort;
import com.bank.challenge.domain.service.BankAccountService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BankAccountServiceImpl implements BankAccountService {

  private static final Pattern ACCOUNT_NUMBER_PATTERN = Pattern.compile("ACC-[0-9]{3,10}");

  private final BankAccountRepositoryPort repository;


  @Override
  @Cacheable("accounts_all")
  public List<BankAccount> findAll() {
    log.info("Fetching all bank accounts");
    List<BankAccount> accounts = repository.findAll();
    log.debug("Fetched {} accounts", accounts.size());
    return accounts;
  }

  @Override
  public Page<BankAccount> list(Pageable pageable) {
    log.info("Listing accounts page={} size={}", pageable.getPageNumber(), pageable.getPageSize());
    return repository.findAll(pageable);
  }

  @Override
  public Page<BankAccount> search(String holder, AccountType type, Pageable pageable) {
    log.info("Searching accounts holder='{}' type='{}'", holder, type);
    return repository.search(holder, type, pageable);
  }

  @Override
  public BankAccount findById(Long id) {
    log.info("Fetching account by id={}", id);
    return repository.findById(id)
            .map(acc -> {
              log.debug("Account found id={} number={}", acc.getId(), acc.getAccountNumber());
              return acc;
            })
            .orElseThrow(() -> {
              log.warn("Account not found id={}", id);
              return new BankAccountException(BankAccountErrorCode.ACCOUNT_NOT_FOUND, String.valueOf(id));
            });
  }

  @Override
  @Transactional
  public BankAccount create(BankAccount input) {
    log.info("Creating account number={}", input.getAccountNumber());

    validate(input, true);
    ensureAccountNumberIsUnique(input.getAccountNumber());

    BankAccount newAccount = new BankAccount(
            null,
            input.getAccountNumber().trim(),
            input.getHolderName().trim(),
            input.getType(),
            input.getBalance(),
            LocalDateTime.now(),
            input.getMeta()
    );

    BankAccount saved = repository.save(newAccount);
    log.debug("Account created id={} number={}", saved.getId(), saved.getAccountNumber());
    return saved;
  }

  @Override
  @Transactional
  public BankAccount update(Long id, BankAccount input) {
    log.info("Updating account id={}", id);

    BankAccount existing = findById(id);
    validate(input, false);

    BankAccount updatedAccount = new BankAccount(
            existing.getId(),
            existing.getAccountNumber(), // account number is immutable
            input.getHolderName().trim(),
            input.getType(),
            input.getBalance(),
            existing.getCreatedAt(),
            input.getMeta() == null ? existing.getMeta() : input.getMeta()
    );

    BankAccount saved = repository.save(updatedAccount);
    log.debug("Account updated id={} number={}", saved.getId(), saved.getAccountNumber());
    return saved;
  }

  @Override
  @Transactional
  public void delete(Long id) {
    log.info("Deleting account id={}", id);
    // ensures it exists or throws
    findById(id);
    repository.deleteById(id);
    log.debug("Account deleted id={}", id);
  }

  @Override
  @Transactional
  public BankAccount deposit(Long id, BigDecimal amount) {
    log.info("Depositing amount={} into id={}", amount, id);

    ensurePositiveAmount(amount);
    BankAccount account = findById(id);

    BankAccount credited = withNewBalance(account, account.getBalance().add(amount));
    BankAccount saved = repository.save(credited);

    log.debug("Deposit completed id={} newBalance={}", saved.getId(), saved.getBalance());
    return saved;
  }

  @Override
  @Transactional
  public BankAccount withdraw(Long id, BigDecimal amount) {
    log.info("Withdrawing amount={} from id={}", amount, id);

    ensurePositiveAmount(amount);
    BankAccount account = findById(id);
    ensureSufficientFunds(account.getBalance(), amount);

    BankAccount debited = withNewBalance(account, account.getBalance().subtract(amount));
    BankAccount saved = repository.save(debited);

    log.debug("Withdraw completed id={} newBalance={}", saved.getId(), saved.getBalance());
    return saved;
  }

  @Override
  @Transactional
  public void transfer(Long fromId, Long toId, BigDecimal amount) {
    log.info("Transferring amount={} from={} to={}", amount, fromId, toId);

    if (Objects.equals(fromId, toId)) {
      throw new BankAccountException(BankAccountErrorCode.INVALID_ACCOUNT_DATA, "fromId == toId");
    }
    ensurePositiveAmount(amount);

    BankAccount from = findById(fromId);
    BankAccount to = findById(toId);
    ensureSufficientFunds(from.getBalance(), amount);

    BankAccount debitedFrom = withNewBalance(from, from.getBalance().subtract(amount));
    BankAccount creditedTo = withNewBalance(to, to.getBalance().add(amount));

    repository.save(debitedFrom);
    repository.save(creditedTo);

    log.debug("Transfer completed from={} to={} amount={}", fromId, toId, amount);
  }


  private void validate(BankAccount account, boolean creating) {
    if (account == null) {
      log.error("BankAccount input is null");
      throw new BankAccountException(BankAccountErrorCode.INVALID_ACCOUNT_DATA);
    }

    if (creating) {
      String accountNumber = account.getAccountNumber();
      if (accountNumber == null || accountNumber.isBlank() ||
              !ACCOUNT_NUMBER_PATTERN.matcher(accountNumber).matches()) {
        log.error("Invalid accountNumber='{}'", accountNumber);
        throw new BankAccountException(BankAccountErrorCode.ACCOUNT_NUMBER_INVALID);
      }
    }

    if (account.getHolderName() == null || account.getHolderName().isBlank()) {
      log.error("Holder name is null or blank");
      throw new BankAccountException(BankAccountErrorCode.HOLDER_NAME_INVALID);
    }

    if (account.getType() == null ||
            (account.getType() != AccountType.SAVINGS && account.getType() != AccountType.CHECKING)) {
      log.error("Account type invalid: {}", account.getType());
      throw new BankAccountException(BankAccountErrorCode.ACCOUNT_TYPE_INVALID);
    }

    if (account.getBalance() == null || account.getBalance().compareTo(BigDecimal.ZERO) < 0) {
      log.error("Balance is null or negative: {}", account.getBalance());
      throw new BankAccountException(BankAccountErrorCode.NEGATIVE_BALANCE);
    }
  }

  private void ensureAccountNumberIsUnique(String accountNumber) {
    repository.findByAccountNumber(accountNumber).ifPresent(existing -> {
      log.error("Account number already exists: {}", accountNumber);
      throw new BankAccountException(BankAccountErrorCode.ACCOUNT_ALREADY_EXISTS, existing.getAccountNumber());
    });
  }

  private void ensurePositiveAmount(BigDecimal amount) {
    if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
      log.error("Amount is null or not positive: {}", amount);
      throw new BankAccountException(BankAccountErrorCode.AMOUNT_INVALID);
    }
  }

  private void ensureSufficientFunds(BigDecimal balance, BigDecimal amount) {
    if (balance.compareTo(amount) < 0) {
      log.warn("Insufficient funds: balance={} amount={}", balance, amount);
      throw new BankAccountException(BankAccountErrorCode.INSUFFICIENT_FUNDS);
    }
  }

  private BankAccount withNewBalance(BankAccount base, BigDecimal newBalance) {
    return new BankAccount(
            base.getId(),
            base.getAccountNumber(),
            base.getHolderName(),
            base.getType(),
            newBalance,
            base.getCreatedAt(),
            base.getMeta()
    );
  }
}
