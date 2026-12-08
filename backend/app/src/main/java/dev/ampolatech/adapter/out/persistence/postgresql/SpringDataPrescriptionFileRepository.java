package dev.ampolatech.adapter.out.persistence.postgresql;

import dev.ampolatech.adapter.out.persistence.postgresql.PrescriptionFileEntity.PrescriptionFileId;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataPrescriptionFileRepository
    extends JpaRepository<PrescriptionFileEntity, PrescriptionFileId> {

  Optional<PrescriptionFileEntity> findByPrescriptionIdAndPositionAndPharmacyId(
      UUID prescriptionId, int position, UUID pharmacyId);

  // Each method below reads a record projection: its statement selects the record's columns alone,
  // never the content.
  List<PrescriptionFileName> findByPrescriptionIdInAndPharmacyIdOrderByPrescriptionIdAscPositionAsc(
      Collection<UUID> prescriptionIds, UUID pharmacyId);

  List<PrescriptionFileName> findByPrescriptionIdAndPharmacyIdOrderByPositionAsc(
      UUID prescriptionId, UUID pharmacyId);

  /** A file's name, with the prescription the file belongs to. */
  record PrescriptionFileName(UUID prescriptionId, String name) {}
}
