package dev.ampolatech.port.out;

import dev.ampolatech.domain.PharmacyId;
import dev.ampolatech.domain.Prescription;
import dev.ampolatech.domain.PrescriptionFile;
import dev.ampolatech.domain.PrescriptionId;
import java.util.Optional;

/**
 * Every method works within the pharmacy it is given: a prescription of another pharmacy is never
 * stored or found (ADR 0003).
 */
public interface PrescriptionRepositoryPort {

  /**
   * Stores a prescription the pharmacy registered, with every file or with none. It throws an
   * {@link IllegalArgumentException} for a prescription of another pharmacy.
   */
  void save(Prescription prescription, PharmacyId pharmacyId);

  /** Whether the pharmacy has a prescription with this id. */
  boolean existsById(PrescriptionId id, PharmacyId pharmacyId);

  /**
   * The file at {@code position} among the files of the pharmacy's prescription with this id,
   * counting from 0, content included.
   */
  Optional<PrescriptionFile> findFile(PrescriptionId id, int position, PharmacyId pharmacyId);
}
