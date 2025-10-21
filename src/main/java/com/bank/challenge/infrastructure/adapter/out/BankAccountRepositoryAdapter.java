package com.bank.challenge.infrastructure.adapter.out;

import com.bank.challenge.domain.model.AccountType;
import com.bank.challenge.domain.model.BankAccount;
import com.bank.challenge.domain.repository.BankAccountRepositoryPort;
import com.bank.challenge.infrastructure.adapter.out.jpa.BankAccountEntity;
import com.bank.challenge.infrastructure.adapter.out.jpa.BankAccountJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;


@Repository
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BankAccountRepositoryAdapter implements BankAccountRepositoryPort {

  private final BankAccountJpaRepository bankAccountJpaRepository;

  @Override
  public Optional<BankAccount> findById(Long id) {
    return bankAccountJpaRepository.findById(id)
            .map(BankAccountMapper::toDomain);
  }

  @Override
  public Optional<BankAccount> findByAccountNumber(String accountNumber) {
    return bankAccountJpaRepository.findByAccountNumber(accountNumber)
            .map(BankAccountMapper::toDomain);
  }

  @Override
  public List<BankAccount> findAll() {
    return bankAccountJpaRepository.findAll()
            .stream()
            .map(BankAccountMapper::toDomain)
            .toList();
  }

  @Override
  public Page<BankAccount> findAll(Pageable pageable) {
    return bankAccountJpaRepository.findAll(pageable)
            .map(BankAccountMapper::toDomain);
  }

  @Override
  public Page<BankAccount> search(String holderNameFilter, AccountType accountTypeFilter, Pageable pageable) {

    Specification<BankAccountEntity> specification = (entityRoot, query, criteriaBuilder) ->
            criteriaBuilder.conjunction();

    // Si se proporciona un filtro por nombre del titular, lo agregamos
    if (holderNameFilter != null && !holderNameFilter.isBlank()) {
      specification = specification.and(
              BankAccountSpecs.holderLike(holderNameFilter)
      );
    }

    // Si se proporciona un filtro por tipo de cuenta, lo agregamos
    if (accountTypeFilter != null) {
      specification = specification.and(
              BankAccountSpecs.typeEquals(accountTypeFilter)
      );
    }

    // Ejecutamos la búsqueda paginada y convertimos cada entidad a su modelo de dominio
    return bankAccountJpaRepository.findAll(specification, pageable)
            .map(BankAccountMapper::toDomain);
  }

  @Override
  @Transactional
  public BankAccount save(BankAccount account) {
    if (account.getId() == null) {
      BankAccountEntity toCreate = BankAccountMapper.toEntity(account);
      BankAccountEntity created = bankAccountJpaRepository.save(toCreate);
      return BankAccountMapper.toDomain(created);
    }

    BankAccountEntity managed = bankAccountJpaRepository.findById(account.getId())
            .orElseThrow(() -> new IllegalStateException(
                    "Trying to update non-existing account id=" + account.getId()));

    applyMutableFields(managed, account);

    BankAccountEntity saved = bankAccountJpaRepository.save(managed);
    return BankAccountMapper.toDomain(saved);
  }

  private void applyMutableFields(BankAccountEntity target, BankAccount source) {
    target.setHolderName(source.getHolderName());
    target.setType(source.getType());
    target.setBalance(source.getBalance());
  }

  @Override
  @Transactional
  public void deleteById(Long id) {
    bankAccountJpaRepository.deleteById(id);
  }
}
