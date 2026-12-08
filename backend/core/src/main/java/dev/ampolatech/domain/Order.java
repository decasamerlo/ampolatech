package dev.ampolatech.domain;

import dev.ampolatech.domain.InvalidInputException.Code;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * A pharmacy's record of what to prepare for one patient. It may refer to the prescription it was
 * registered from, and needs none. {@code registeredBy} is the user who registered it, who works
 * for the order's pharmacy.
 */
public record Order(
    OrderId id,
    PharmacyId pharmacyId,
    String patientName,
    String doctorName,
    Optional<PrescriptionId> prescriptionId,
    Instant registeredAt,
    UserId registeredBy) {

  public Order {
    Objects.requireNonNull(id, "id must not be null");
    Objects.requireNonNull(pharmacyId, "pharmacyId must not be null");
    Objects.requireNonNull(patientName, "patientName must not be null");
    Objects.requireNonNull(doctorName, "doctorName must not be null");
    Objects.requireNonNull(prescriptionId, "prescriptionId must not be null");
    Objects.requireNonNull(registeredAt, "registeredAt must not be null");
    Objects.requireNonNull(registeredBy, "registeredBy must not be null");
    if (patientName.isBlank()) {
      throw new InvalidInputException("patientName", Code.BLANK);
    }
    if (doctorName.isBlank()) {
      throw new InvalidInputException("doctorName", Code.BLANK);
    }
  }

  /**
   * Registers an order, each name stripped of the whitespace at either end, which is what it stores
   * and answers.
   */
  public static Order create(
      OrderId id,
      PharmacyId pharmacyId,
      String patientName,
      String doctorName,
      Optional<PrescriptionId> prescriptionId,
      Instant registeredAt,
      UserId registeredBy) {
    Objects.requireNonNull(patientName, "patientName must not be null");
    Objects.requireNonNull(doctorName, "doctorName must not be null");

    // strip(), not trim(): it removes the whitespace isBlank() counts, such as an em space, where
    // trim() removes only the characters up to U+0020.
    return new Order(
        id,
        pharmacyId,
        patientName.strip(),
        doctorName.strip(),
        prescriptionId,
        registeredAt,
        registeredBy);
  }
}
