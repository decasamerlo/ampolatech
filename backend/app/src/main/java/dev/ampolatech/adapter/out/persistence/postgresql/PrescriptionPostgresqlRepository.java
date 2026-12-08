package dev.ampolatech.adapter.out.persistence.postgresql;

import dev.ampolatech.domain.PharmacyId;
import dev.ampolatech.domain.Prescription;
import dev.ampolatech.domain.PrescriptionFile;
import dev.ampolatech.domain.PrescriptionId;
import dev.ampolatech.port.out.PrescriptionRepositoryPort;
import java.util.Optional;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// A @Component, not a @Repository, so a port's caller receives the exception thrown here: the
// exception translation @Repository turns on would rewrap an IllegalStateException or an
// IllegalArgumentException as Spring's InvalidDataAccessApiUsageException.
@Component
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
class PrescriptionPostgresqlRepository implements PrescriptionRepositoryPort {

  private final SpringDataPrescriptionRepository prescriptions;
  private final SpringDataPrescriptionFileRepository files;
  private final PrescriptionPersistenceMapper mapper;

  // One transaction for the prescription's row and its files' rows, so a file that fails to store
  // leaves no prescription behind.
  @Override
  @Transactional
  public void save(Prescription prescription, PharmacyId pharmacyId) {
    if (!prescription.pharmacyId().equals(pharmacyId)) {
      throw new IllegalArgumentException(
          "Prescription "
              + prescription.id().value()
              + " is of pharmacy "
              + prescription.pharmacyId().value()
              + ", not of pharmacy "
              + pharmacyId.value());
    }

    prescriptions.save(mapper.toEntity(prescription));
    files.saveAll(mapper.toFileEntities(prescription));
  }

  @Override
  public boolean existsById(PrescriptionId id, PharmacyId pharmacyId) {
    return prescriptions.existsByIdAndPharmacyId(id.value(), pharmacyId.value());
  }

  @Override
  public Optional<PrescriptionFile> findFile(
      PrescriptionId id, int position, PharmacyId pharmacyId) {
    return files
        .findByPrescriptionIdAndPositionAndPharmacyId(id.value(), position, pharmacyId.value())
        .map(mapper::toDomainFile);
  }
}
