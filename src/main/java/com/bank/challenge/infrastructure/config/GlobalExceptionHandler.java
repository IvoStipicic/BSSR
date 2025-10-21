package com.bank.challenge.infrastructure.config;

import com.bank.challenge.domain.exceptions.BankAccountException;
import com.bank.challenge.domain.exceptions.error.BankAccountErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final String PROP_TIMESTAMP     = "timestamp";
  private static final String PROP_ERRORS        = "errors";
  private static final String PROP_CORRELATIONID = "correlationId";
  private static final String MDC_CID            = "cid";

  // ======= Domain exceptions =======

  @ExceptionHandler(BankAccountException.class)
  public ResponseEntity<ProblemDetail> handleDomain(BankAccountException ex, HttpServletRequest req) {
    HttpStatus status = (ex.getErrorCode() == BankAccountErrorCode.ACCOUNT_NOT_FOUND)
            ? HttpStatus.NOT_FOUND
            : HttpStatus.BAD_REQUEST;

    logAtLevelForDomain(status, ex);

    ProblemDetail pd = base(status, ex.getErrorCode().name(), ex.getMessage(), req);
    if (ex.getDetail() != null) {
      pd.setProperty("detailHint", ex.getDetail());
    }
    pd.setType(typeUri("domain/" + ex.getErrorCode().name().toLowerCase()));
    return ResponseEntity.of(pd).build();
  }

  // ======= Bean Validation (body) =======

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
    Map<String, String> errors = new HashMap<>();
    ex.getBindingResult().getFieldErrors()
            .forEach(err -> errors.put(err.getField(), err.getDefaultMessage()));

    ProblemDetail pd = base(HttpStatus.BAD_REQUEST,
            BankAccountErrorCode.INVALID_ACCOUNT_DATA.name(),
            "Request body validation failed",
            req);
    pd.setType(typeUri("validation/body"));
    pd.setProperty(PROP_ERRORS, errors);

    log.warn("Validation error: {}", errors);
    return ResponseEntity.of(pd).build();
  }

  // ======= Bean Validation (params/path/query) =======

  @ExceptionHandler(ConstraintViolationException.class)
  public ResponseEntity<ProblemDetail> handleViolation(ConstraintViolationException ex, HttpServletRequest req) {
    Map<String, String> errors = new HashMap<>();
    for (ConstraintViolation<?> v : ex.getConstraintViolations()) {
      errors.put(v.getPropertyPath().toString(), v.getMessage());
    }

    ProblemDetail pd = base(HttpStatus.BAD_REQUEST,
            BankAccountErrorCode.INVALID_ACCOUNT_DATA.name(),
            "Request parameter validation failed",
            req);
    pd.setType(typeUri("validation/params"));
    pd.setProperty(PROP_ERRORS, errors);

    log.warn("Constraint violations: {}", errors);
    return ResponseEntity.of(pd).build();
  }

  // ======= Wrong types in params/path =======

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ProblemDetail> handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest req) {
    String detail = "Parameter '%s' expects type '%s' but value was '%s'"
            .formatted(ex.getName(),
                    ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "unknown",
                    ex.getValue());

    ProblemDetail pd = base(HttpStatus.BAD_REQUEST, "TYPE_MISMATCH", detail, req);
    pd.setType(typeUri("validation/type-mismatch"));
    log.warn("Type mismatch: {}", detail);
    return ResponseEntity.of(pd).build();
  }

  // ======= JSON malformado / body inválido =======

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ProblemDetail> handleNotReadable(HttpMessageNotReadableException ex, HttpServletRequest req) {
    ProblemDetail pd = base(HttpStatus.BAD_REQUEST, "MESSAGE_NOT_READABLE", "Malformed JSON or unreadable request body", req);
    pd.setType(typeUri("http/message-not-readable"));
    log.warn("Message not readable: {}", ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : ex.getMessage());
    return ResponseEntity.of(pd).build();
  }

  // ======= Falta parámetro requerido =======

  @ExceptionHandler(MissingServletRequestParameterException.class)
  public ResponseEntity<ProblemDetail> handleMissingParam(MissingServletRequestParameterException ex, HttpServletRequest req) {
    String detail = "Missing required parameter '%s' of type '%s'".formatted(ex.getParameterName(), ex.getParameterType());
    ProblemDetail pd = base(HttpStatus.BAD_REQUEST, "MISSING_PARAMETER", detail, req);
    pd.setType(typeUri("http/missing-parameter"));
    log.warn("Missing parameter: {}", detail);
    return ResponseEntity.of(pd).build();
  }

  // ======= 404 rutas inexistentes (si tenés throw-exception-if-no-handler=true) =======

  @ExceptionHandler(NoHandlerFoundException.class)
  public ResponseEntity<ProblemDetail> handleNoHandler(NoHandlerFoundException ex, HttpServletRequest req) {
    ProblemDetail pd = base(HttpStatus.NOT_FOUND, "NOT_FOUND", "Resource not found", req);
    pd.setType(typeUri("http/not-found"));
    log.warn("No handler for {} {}", ex.getHttpMethod(), ex.getRequestURL());
    return ResponseEntity.of(pd).build();
  }

  // ======= Catch-all =======

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ProblemDetail> handleGeneric(Exception ex, HttpServletRequest req) {
    log.error("Unhandled error", ex);
    ProblemDetail pd = base(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", ex.getMessage(), req);
    pd.setType(typeUri("internal/error"));
    return ResponseEntity.of(pd).build();
  }

  // ======= Helpers =======

  private ProblemDetail base(HttpStatus status, String title, String detail, HttpServletRequest req) {
    ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
    pd.setTitle(title);
    pd.setInstance(URI.create(req.getRequestURI()));
    pd.setProperty(PROP_TIMESTAMP, LocalDateTime.now());
    String cid = MDC.get(MDC_CID);
    if (cid != null) {
      pd.setProperty(PROP_CORRELATIONID, cid);
    }
    return pd;
  }

  private URI typeUri(String suffix) {
    return URI.create("https://errors.bank.local/" + suffix);
  }

  private void logAtLevelForDomain(HttpStatus status, BankAccountException ex) {
    if (status.is4xxClientError()) {
      log.warn("Domain error [{}]: code={}, detail={}", status.value(), ex.getErrorCode(), ex.getDetail());
    } else {
      log.error("Domain error [{}]: code={}, detail={}", status.value(), ex.getErrorCode(), ex.getDetail(), ex);
    }
  }
}
