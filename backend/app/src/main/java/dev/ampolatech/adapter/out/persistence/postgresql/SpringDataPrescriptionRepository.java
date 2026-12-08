package dev.ampolatech.adapter.out.persistence.postgresql;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataPrescriptionRepository extends JpaRepository<PrescriptionEntity, UUID> {

  boolean existsByIdAndPharmacyId(UUID id, UUID pharmacyId);
}
