package dev.ampolatech.adapter.out.persistence.postgresql;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

/**
 * A prescription without its files. It has no association with {@link PrescriptionFileEntity}:
 * {@link PrescriptionPostgresqlRepository} stores the files itself, each with the pharmacy the
 * prescription has (ADR 0003).
 */
@Entity
@Table(name = "prescription")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PACKAGE)
class PrescriptionEntity {

  @Id
  @Column(name = "id", nullable = false)
  private UUID id;

  @Column(name = "pharmacy_id", nullable = false)
  private UUID pharmacyId;

  @Column(name = "registered_at", nullable = false)
  private Instant registeredAt;

  @Column(name = "registered_by", nullable = false)
  private UUID registeredBy;
}
