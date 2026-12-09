package dev.ampolatech.port.out;

import dev.ampolatech.domain.PharmacyId;
import dev.ampolatech.domain.Prescription;
import dev.ampolatech.domain.PrescriptionFile;
import dev.ampolatech.domain.PrescriptionId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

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

  /**
   * The names of the files of the pharmacy's prescription with this id, in their order, without the
   * files' content. Empty when the pharmacy has no prescription with this id.
   */
  Optional<FileNames> findFileNames(PrescriptionId id, PharmacyId pharmacyId);

  /**
   * The names of the files of each of the pharmacy's prescriptions among {@code ids}, without the
   * files' content: a file is up to 10 MB. A prescription the pharmacy doesn't have is left out.
   */
  List<FileNames> listFileNames(Set<PrescriptionId> ids, PharmacyId pharmacyId);

  /** The names of a prescription's files, in their order. */
  record FileNames(PrescriptionId prescriptionId, List<String> names) {}
}
