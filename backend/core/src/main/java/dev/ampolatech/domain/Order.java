package dev.ampolatech.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * A pharmacy's record of what to prepare for one patient. {@code registeredBy} is the user who
 * registered it, who works for the order's pharmacy.
 */
public record Order(
    OrderId id,
    PharmacyId pharmacyId,
    String patientName,
    String doctorName,
    Instant registeredAt,
    UserId registeredBy) {

  public Order {
    Objects.requireNonNull(id, "id must not be null");
    Objects.requireNonNull(pharmacyId, "pharmacyId must not be null");
    Objects.requireNonNull(patientName, "patientName must not be null");
    Objects.requireNonNull(doctorName, "doctorName must not be null");
    Objects.requireNonNull(registeredAt, "registeredAt must not be null");
    Objects.requireNonNull(registeredBy, "registeredBy must not be null");
    if (patientName.isBlank()) {
      throw new IllegalArgumentException("patientName must not be blank");
    }
    if (doctorName.isBlank()) {
      throw new IllegalArgumentException("doctorName must not be blank");
    }
  }
}
