package dev.ampolatech.adapter.out.persistence.postgresql;

import dev.ampolatech.adapter.out.persistence.postgresql.PrescriptionFileEntity.PrescriptionFileId;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataPrescriptionFileRepository
    extends JpaRepository<PrescriptionFileEntity, PrescriptionFileId> {}
