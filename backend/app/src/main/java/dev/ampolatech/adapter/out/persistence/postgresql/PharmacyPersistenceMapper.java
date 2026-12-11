package dev.ampolatech.adapter.out.persistence.postgresql;

import dev.ampolatech.domain.Pharmacy;
import dev.ampolatech.domain.PharmacyId;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
class PharmacyPersistenceMapper {

  private final AuditTrailPersistenceMapper auditTrails;

  Pharmacy toDomain(PharmacyEntity entity) {
    return new Pharmacy(
        PharmacyId.of(entity.getId()),
        entity.getName(),
        auditTrails.toDomain(entity.getAuditTrail()));
  }
}
