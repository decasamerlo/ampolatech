package dev.ampolatech.adapter.out.persistence.postgresql;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "app_order")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PACKAGE)
class OrderEntity {

  @Id
  @Column(name = "id", nullable = false)
  @Getter(AccessLevel.PACKAGE)
  private UUID id;

  @Column(name = "pharmacy_id", nullable = false)
  @Getter(AccessLevel.PACKAGE)
  private UUID pharmacyId;

  @Column(name = "patient_name", nullable = false)
  @Getter(AccessLevel.PACKAGE)
  private String patientName;

  @Column(name = "doctor_name", nullable = false)
  @Getter(AccessLevel.PACKAGE)
  private String doctorName;

  @Column(name = "prescription_id", nullable = true)
  @Getter(AccessLevel.PACKAGE)
  private UUID prescriptionId;

  @Embedded
  @Getter(AccessLevel.PACKAGE)
  private AuditTrailColumns auditTrail;
}
