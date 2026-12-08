package dev.ampolatech.domain;

import java.util.Objects;

/**
 * An input the domain refuses: the field refused, and the code of the rule the field broke. The
 * message carries nothing the input held.
 *
 * <p>A type names the field as far as it knows it. A value object names its own component, and
 * whoever holds the value object in a list names the element by its position instead, as {@link
 * Prescription#fileField(int)} does.
 */
public final class InvalidInputException extends RuntimeException {

  private final String field;
  private final Code code;

  public InvalidInputException(String field, Code code) {
    super(
        Objects.requireNonNull(field, "field must not be null")
            + " refused: "
            + Objects.requireNonNull(code, "code must not be null"));
    this.field = field;
    this.code = code;
  }

  public String field() {
    return field;
  }

  public Code code() {
    return code;
  }

  /** The rule a refused field broke. */
  public enum Code {
    /** A name is empty or holds whitespace alone. */
    BLANK,
    /** An id names nothing the pharmacy has. */
    UNKNOWN,
    /** A file has no bytes. */
    EMPTY,
    /** A file's name is blank. */
    BLANK_NAME,
    /** A file is over the size a prescription is registered with. */
    TOO_LARGE,
    /** A file's content is of a type no prescription is registered with. */
    UNSUPPORTED_TYPE
  }
}
