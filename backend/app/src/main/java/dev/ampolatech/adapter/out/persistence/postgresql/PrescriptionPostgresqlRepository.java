package dev.ampolatech.adapter.out.persistence.postgresql;

import dev.ampolatech.adapter.out.persistence.postgresql.SpringDataPrescriptionFileRepository.PrescriptionFileName;
import dev.ampolatech.domain.PharmacyId;
import dev.ampolatech.domain.Prescription;
import dev.ampolatech.domain.PrescriptionFile;
import dev.ampolatech.domain.PrescriptionId;
import dev.ampolatech.port.out.PrescriptionRepositoryPort;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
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

  @Override
  public Optional<FileNames> findFileNames(PrescriptionId id, PharmacyId pharmacyId) {
    List<String> names =
        files
            .findByPrescriptionIdAndPharmacyIdOrderByPositionAsc(id.value(), pharmacyId.value())
            .stream()
            .map(PrescriptionFileName::name)
            .toList();
    return names.isEmpty() ? Optional.empty() : Optional.of(new FileNames(id, names));
  }

  // The rows come by prescription and position, and the grouping keeps each prescription's names
  // in the order they came.
  @Override
  public List<FileNames> listFileNames(Set<PrescriptionId> ids, PharmacyId pharmacyId) {
    List<PrescriptionFileName> names =
        files.findByPrescriptionIdInAndPharmacyIdOrderByPrescriptionIdAscPositionAsc(
            ids.stream().map(PrescriptionId::value).toList(), pharmacyId.value());
    Map<UUID, List<String>> namesByPrescription =
        names.stream()
            .collect(
                Collectors.groupingBy(
                    PrescriptionFileName::prescriptionId,
                    LinkedHashMap::new,
                    Collectors.mapping(PrescriptionFileName::name, Collectors.toList())));
    return namesByPrescription.entrySet().stream()
        .map(entry -> new FileNames(PrescriptionId.of(entry.getKey()), entry.getValue()))
        .toList();
  }
}
