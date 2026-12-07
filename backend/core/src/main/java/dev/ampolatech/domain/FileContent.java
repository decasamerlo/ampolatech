package dev.ampolatech.domain;

import dev.ampolatech.domain.InvalidInputException.Code;
import java.util.Arrays;
import java.util.Objects;

/**
 * The bytes of a file, at least one. It copies the array it is given and the array it gives out, so
 * nothing outside changes it, and two contents of the same bytes are equal.
 */
public record FileContent(byte[] bytes) {

  public FileContent {
    Objects.requireNonNull(bytes, "bytes must not be null");
    if (bytes.length == 0) {
      throw new InvalidInputException("bytes", Code.EMPTY);
    }
    bytes = bytes.clone();
  }

  @Override
  public byte[] bytes() {
    return bytes.clone();
  }

  public int size() {
    return bytes.length;
  }

  // A record compares an array component by identity, and prints its identity too.
  @Override
  public boolean equals(Object other) {
    return other instanceof FileContent content && Arrays.equals(bytes, content.bytes);
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(bytes);
  }

  @Override
  public String toString() {
    return "FileContent[" + bytes.length + " bytes]";
  }
}
