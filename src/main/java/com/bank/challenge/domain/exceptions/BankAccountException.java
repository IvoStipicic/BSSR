package com.bank.challenge.domain.exceptions;

import com.bank.challenge.domain.exceptions.error.BankAccountErrorCode;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.io.Serial;

@Getter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BankAccountException extends RuntimeException {

  @Serial
  private static final long serialVersionUID = 1L;

  private final BankAccountErrorCode errorCode;
  private final String detail;

  public BankAccountException(BankAccountErrorCode code) {
    super(formatMessage(code, null));
    this.errorCode = requireNonNull(code);
    this.detail = null;
  }

  public BankAccountException(BankAccountErrorCode code, String detail) {
    super(formatMessage(code, detail));
    this.errorCode = requireNonNull(code);
    this.detail = detail;
  }

  public BankAccountException(BankAccountErrorCode code, Throwable cause) {
    super(formatMessage(code, null), cause);
    this.errorCode = requireNonNull(code);
    this.detail = null;
  }

  public BankAccountException(BankAccountErrorCode code, String detail, Throwable cause) {
    super(formatMessage(code, detail), cause);
    this.errorCode = requireNonNull(code);
    this.detail = detail;
  }

  private static String formatMessage(BankAccountErrorCode code, String detail) {
    String base = (code == null ? "UNKNOWN_ERROR" : code.getMessage());
    return (detail == null || detail.isBlank()) ? base : base + " - " + detail;
  }

  private static BankAccountErrorCode requireNonNull(BankAccountErrorCode code) {
    if (code == null) {
      throw new IllegalArgumentException("errorCode cannot be null");
    }
    return code;
  }
}
