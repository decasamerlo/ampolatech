package dev.ampolatech.adapter.out.persistence.postgresql;

import dev.ampolatech.domain.AuditTrail;
import dev.ampolatech.domain.UserId;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class AuditTrailPersistenceMapper {

  AuditTrail toDomain(AuditTrailColumns columns) {
    return new AuditTrail(
        columns.createdAt(),
        user(columns.createdBy()),
        columns.updatedAt(),
        user(columns.updatedBy()),
        Optional.ofNullable(columns.deletedAt()),
        user(columns.deletedBy()));
  }

  AuditTrailColumns toColumns(AuditTrail auditTrail) {
    return new AuditTrailColumns(
        auditTrail.createdAt(),
        uuid(auditTrail.createdBy()),
        auditTrail.updatedAt(),
        uuid(auditTrail.updatedBy()),
        auditTrail.deletedAt().orElse(null),
        uuid(auditTrail.deletedBy()));
  }

  private static Optional<UserId> user(UUID id) {
    return Optional.ofNullable(id).map(UserId::of);
  }

  private static UUID uuid(Optional<UserId> user) {
    return user.map(UserId::value).orElse(null);
  }
}
