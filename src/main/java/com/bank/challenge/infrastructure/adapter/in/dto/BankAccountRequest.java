package com.bank.challenge.infrastructure.adapter.in.dto;

import com.bank.challenge.domain.model.AccountType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record BankAccountRequest(

        @NotBlank(
                groups = ValidationGroups.Create.class,
                message = "accountNumber is required on create"
        )
        @Pattern(
                regexp = "ACC-[0-9]{3,10}",
                message = "accountNumber must match ACC-###...",
                groups = ValidationGroups.Create.class
        )
        String accountNumber,

        @NotBlank(
                groups = {ValidationGroups.Create.class, ValidationGroups.Update.class},
                message = "holderName is required"
        )
        @Size(
                min = 3, max = 120,
                groups = {ValidationGroups.Create.class, ValidationGroups.Update.class},
                message = "holderName length must be between 3 and 120"
        )
        @Pattern(
                regexp = "^[\\p{L} .'-]+$",
                message = "holderName contains invalid characters",
                groups = {ValidationGroups.Create.class, ValidationGroups.Update.class}
        )
        String holderName,

        @NotNull(
                groups = {ValidationGroups.Create.class, ValidationGroups.Update.class},
                message = "type is required"
        )
        AccountType type,

        @NotNull(
                groups = {ValidationGroups.Create.class, ValidationGroups.Update.class},
                message = "balance is required"
        )
        @DecimalMin(
                value = "0.00",
                inclusive = true,
                groups = {ValidationGroups.Create.class, ValidationGroups.Update.class},
                message = "balance must be >= 0.00"
        )
        BigDecimal balance

) {}
