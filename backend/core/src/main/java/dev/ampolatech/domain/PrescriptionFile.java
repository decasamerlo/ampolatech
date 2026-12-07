package dev.ampolatech.domain;

import dev.ampolatech.domain.InvalidInputException.Code;
import java.util.Objects;

/**
 * One file of a prescription, such as a photo of a page: the name it arrived with, the media type
 * its content shows, such as {@code image/jpeg}, and the content.
 */
public record PrescriptionFile(String name, String mediaType, FileContent content) {

  public PrescriptionFile {
    Objects.requireNonNull(name, "name must not be null");
    Objects.requireNonNull(mediaType, "mediaType must not be null");
    Objects.requireNonNull(content, "content must not be null");
    if (name.isBlank()) {
      throw new InvalidInputException("name", Code.BLANK_NAME);
    }
  }
}
