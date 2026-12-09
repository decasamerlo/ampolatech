package dev.ampolatech.domain;

import java.util.Objects;

/**
 * Something a request named, and the operation reads, isn't there: the code says what. Something of
 * another pharmacy is not found, the same as something that doesn't exist (ADR 0003). The message
 * carries nothing the request held.
 */
public final class NotFoundException extends RuntimeException {

  private final Code code;

  public NotFoundException(Code code) {
    super(Objects.requireNonNull(code, "code must not be null").name());
    this.code = code;
  }

  public Code code() {
    return code;
  }

  /** What a request named that isn't there. */
  public enum Code {
    /** The pharmacy has no order with the id. */
    ORDER_NOT_FOUND,
    /** The order has no prescription. */
    PRESCRIPTION_NOT_FOUND,
    /** The prescription has no file at the position. */
    FILE_NOT_FOUND
  }
}
