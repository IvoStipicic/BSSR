
package com.bank.challenge.domain.exceptions.error;
import lombok.Getter;
@Getter
public enum BankAccountErrorCode {

  ACCOUNT_NOT_FOUND("Account not found"),
  ACCOUNT_ALREADY_EXISTS("Account number already exists"),
  INVALID_ACCOUNT_DATA("Invalid account data"),
  NEGATIVE_BALANCE("Balance cannot be negative"),
  INSUFFICIENT_FUNDS("Insufficient funds"),
  ACCOUNT_NUMBER_INVALID("Account number cannot be null or blank or invalid format"),
  HOLDER_NAME_INVALID("Holder name cannot be null or blank"),
  ACCOUNT_TYPE_INVALID("Account type cannot be null"),
  AMOUNT_INVALID("Amount must be positive");

  private final String message;

  BankAccountErrorCode(String message) {
    this.message = message;
  }

}
