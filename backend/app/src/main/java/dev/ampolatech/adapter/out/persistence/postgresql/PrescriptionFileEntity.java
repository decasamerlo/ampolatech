package dev.ampolatech.adapter.out.persistence.postgresql;

import dev.ampolatech.adapter.out.persistence.postgresql.PrescriptionFileEntity.PrescriptionFileId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** One file of a prescription, at its position among the prescription's files, counting from 0. */
// @IdClass, where Hibernate's guide prefers @EmbeddedId, keeps the key's columns beside pharmacy_id
// as plain fields, so a query names them as it names any other column.
@Entity
@Table(name = "prescription_file")
@IdClass(PrescriptionFileId.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PACKAGE)
class PrescriptionFileEntity {

  @Column(name = "pharmacy_id", nullable = false)
  private UUID pharmacyId;

  @Id
  @Column(name = "prescription_id", nullable = false)
  private UUID prescriptionId;

  @Id
  @Column(name = "position", nullable = false)
  private int position;

  @Column(name = "name", nullable = false)
  @Getter(AccessLevel.PACKAGE)
  private String name;

  @Column(name = "media_type", nullable = false)
  @Getter(AccessLevel.PACKAGE)
  private String mediaType;

  // A plain byte[] maps to bytea. @Lob would map it to oid, a large object outside the table, and
  // the schema validation at start refuses the bytea column.
  @Column(name = "content", nullable = false)
  @Getter(AccessLevel.PACKAGE)
  private byte[] content;

  /**
   * The primary key, prescription_file_pkey. Its components take the names of the {@code @Id}
   * fields above, as an id class's must.
   */
  record PrescriptionFileId(UUID prescriptionId, int position) {}
}
