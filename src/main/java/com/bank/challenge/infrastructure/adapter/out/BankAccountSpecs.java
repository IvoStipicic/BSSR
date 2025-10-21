package com.bank.challenge.infrastructure.adapter.out;

import com.bank.challenge.domain.model.AccountType;
import com.bank.challenge.infrastructure.adapter.out.jpa.BankAccountEntity;
import org.springframework.data.jpa.domain.Specification;

import java.util.Locale;


public final class BankAccountSpecs {

  private static final String ATTR_HOLDER_NAME = "holderName";
  private static final String ATTR_TYPE        = "type";
  private static final char   LIKE_ESCAPE      = '\\';

  private BankAccountSpecs() {
    // utility class
  }

  public static Specification<BankAccountEntity> holderLike(String holder) {
    if (holder == null) {
      return null;
    }

    String trimmed = holder.trim();
    if (trimmed.isBlank()) {
      return null;
    }

    String pattern = "%" + escapeLike(trimmed.toLowerCase(Locale.ROOT)) + "%";

    return (root, query, cb) ->
            cb.like(cb.lower(root.get(ATTR_HOLDER_NAME)), pattern, LIKE_ESCAPE);
  }


  public static Specification<BankAccountEntity> typeEquals(AccountType type) {
    if (type == null) {
      return null;
    }
    return (root, query, cb) -> cb.equal(root.get(ATTR_TYPE), type);
  }

  private static String escapeLike(String input) {
    return input
            .replace("\\", "\\" + LIKE_ESCAPE)
            .replace("%",  LIKE_ESCAPE + "%")
            .replace("_",  LIKE_ESCAPE + "_");
  }
}
