package dev.ampolatech.domain;

import dev.ampolatech.domain.InvalidInputException.Code;
import java.util.Objects;
import java.util.Optional;

/**
 * A pharmacy's record of what to prepare for one patient. It may refer to the prescription it was
 * registered from, and needs none. Its {@code auditTrail} names the user who registered it, who
 * works for the order's pharmacy, as its creator.
 */
public record Order(
    OrderId id,
    PharmacyId pharmacyId,
    String patientName,
    String doctorName,
    Optional<PrescriptionId> prescriptionId,
    AuditTrail auditTrail) {

  public Order {
    Objects.requireNonNull(id, "id must not be null");
    Objects.requireNonNull(pharmacyId, "pharmacyId must not be null");
    Objects.requireNonNull(patientName, "patientName must not be null");
    Objects.requireNonNull(doctorName, "doctorName must not be null");
    Objects.requireNonNull(prescriptionId, "prescriptionId must not be null");
    Objects.requireNonNull(auditTrail, "auditTrail must not be null");
    if (auditTrail.createdBy().isEmpty()) {
      throw new IllegalArgumentException("an order is created by a user");
    }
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
      AuditTrail auditTrail) {
    Objects.requireNonNull(patientName, "patientName must not be null");
    Objects.requireNonNull(doctorName, "doctorName must not be null");

    // strip(), not trim(): it removes the whitespace isBlank() counts, such as an em space, where
    // trim() removes only the characters up to U+0020.
    return new Order(
        id, pharmacyId, patientName.strip(), doctorName.strip(), prescriptionId, auditTrail);
  }
}
