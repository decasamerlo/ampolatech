package dev.ampolatech.domain;

import dev.ampolatech.domain.InvalidInputException.Code;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * The document a doctor wrote, as the sales agent received it: one or more files, in the order they
 * arrived. It needs no order. {@code registeredBy} is the user who registered it, who works for the
 * prescription's pharmacy. {@code files} is an unmodifiable copy of the list given.
 */
public record Prescription(
    PrescriptionId id,
    PharmacyId pharmacyId,
    List<PrescriptionFile> files,
    Instant registeredAt,
    UserId registeredBy) {

  /** The largest file a prescription is registered with, in bytes: 10 MB. */
  private static final int MAX_FILE_SIZE = 10 * 1024 * 1024;

  private static final Set<String> SUPPORTED_MEDIA_TYPES =
      Set.of("image/jpeg", "image/png", "application/pdf");

  public Prescription {
    Objects.requireNonNull(id, "id must not be null");
    Objects.requireNonNull(pharmacyId, "pharmacyId must not be null");
    Objects.requireNonNull(files, "files must not be null");
    Objects.requireNonNull(registeredAt, "registeredAt must not be null");
    Objects.requireNonNull(registeredBy, "registeredBy must not be null");
    // List.copyOf also refuses a null file.
    files = List.copyOf(files);
    if (files.isEmpty()) {
      throw new IllegalArgumentException("files must not be empty");
    }
  }

  /**
   * Registers a prescription. Each file is at most 10 MB and a JPEG, a PNG or a PDF, by the media
   * type it holds. The first file that breaks a rule is refused, for its size before its type, and
   * named by {@link #fileField(int)}.
   */
  public static Prescription create(
      PrescriptionId id,
      PharmacyId pharmacyId,
      List<PrescriptionFile> files,
      Instant registeredAt,
      UserId registeredBy) {
    Objects.requireNonNull(files, "files must not be null");
    for (int position = 0; position < files.size(); position++) {
      PrescriptionFile file = files.get(position);
      if (file.content().size() > MAX_FILE_SIZE) {
        throw new InvalidInputException(fileField(position), Code.TOO_LARGE);
      }
      if (!SUPPORTED_MEDIA_TYPES.contains(file.mediaType())) {
        throw new InvalidInputException(fileField(position), Code.UNSUPPORTED_TYPE);
      }
    }

    return new Prescription(id, pharmacyId, files, registeredAt, registeredBy);
  }

  /**
   * The field a refusal names for the file at {@code position} among a prescription's files,
   * counting from 0: {@code files[1]} for the second.
   */
  public static String fileField(int position) {
    return "files[" + position + "]";
  }
}
