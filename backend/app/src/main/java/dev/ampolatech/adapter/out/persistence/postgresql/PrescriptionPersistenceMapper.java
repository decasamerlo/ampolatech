package dev.ampolatech.adapter.out.persistence.postgresql;

import dev.ampolatech.domain.FileContent;
import dev.ampolatech.domain.Prescription;
import dev.ampolatech.domain.PrescriptionFile;
import java.util.List;
import java.util.stream.IntStream;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
class PrescriptionPersistenceMapper {

  private final AuditTrailPersistenceMapper auditTrails;

  PrescriptionEntity toEntity(Prescription prescription) {
    return new PrescriptionEntity(
        prescription.id().value(),
        prescription.pharmacyId().value(),
        auditTrails.toColumns(prescription.auditTrail()));
  }

  /** The prescription's files, each at its position in {@link Prescription#files()}. */
  List<PrescriptionFileEntity> toFileEntities(Prescription prescription) {
    List<PrescriptionFile> files = prescription.files();
    return IntStream.range(0, files.size())
        .mapToObj(position -> toFileEntity(prescription, position, files.get(position)))
        .toList();
  }

  private static PrescriptionFileEntity toFileEntity(
      Prescription prescription, int position, PrescriptionFile file) {
    return new PrescriptionFileEntity(
        prescription.pharmacyId().value(),
        prescription.id().value(),
        position,
        file.name(),
        file.mediaType(),
        file.content().bytes());
  }

  PrescriptionFile toDomainFile(PrescriptionFileEntity entity) {
    return new PrescriptionFile(
        entity.getName(), entity.getMediaType(), new FileContent(entity.getContent()));
  }
}
