package com.bank.challenge.infrastructure.adapter.in.mapper;

import com.bank.challenge.domain.model.BankAccount;
import com.bank.challenge.infrastructure.adapter.in.dto.BankAccountRequest;
import com.bank.challenge.infrastructure.adapter.in.dto.BankAccountResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;


@Mapper(componentModel = "spring")
public interface BankAccountDtoMapper {

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "meta", expression = "java(java.util.Map.of())")
  @Mapping(target = "createdAt", ignore = true)
  BankAccount toDomain(BankAccountRequest request);

  @Mapping(target = "id", source = "id")
  @Mapping(target = "accountNumber", ignore = true)
  @Mapping(target = "createdAt", ignore = true)
  @Mapping(target = "meta", expression = "java(java.util.Map.of())")
  BankAccount toDomain(Long id, BankAccountRequest request);

  BankAccountResponse toResponse(BankAccount domain);
}