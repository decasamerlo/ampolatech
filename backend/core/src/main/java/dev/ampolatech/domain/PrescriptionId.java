package dev.ampolatech.domain;

import java.util.Objects;
import java.util.UUID;

public record PrescriptionId(UUID value) {

  public PrescriptionId {
    Objects.requireNonNull(value, "PrescriptionId must not be null");
  }

  public static PrescriptionId of(UUID value) {
    return new PrescriptionId(value);
  }
}
