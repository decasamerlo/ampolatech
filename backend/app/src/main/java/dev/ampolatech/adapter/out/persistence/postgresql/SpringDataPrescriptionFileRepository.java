package dev.ampolatech.adapter.out.persistence.postgresql;

import dev.ampolatech.adapter.out.persistence.postgresql.PrescriptionFileEntity.PrescriptionFileId;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataPrescriptionFileRepository
    extends JpaRepository<PrescriptionFileEntity, PrescriptionFileId> {

  Optional<PrescriptionFileEntity> findByPrescriptionIdAndPositionAndPharmacyId(
      UUID prescriptionId, int position, UUID pharmacyId);
}
