package dev.ampolatech.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * When an aggregate was created, last written and deleted, and by which user. A user is empty when
 * no user did what it records, and the deleted pair is empty while the aggregate is live
 * (docs/conventions/hexagonal.md).
 */
public record AuditTrail(
    Instant createdAt,
    Optional<UserId> createdBy,
    Instant updatedAt,
    Optional<UserId> updatedBy,
    Optional<Instant> deletedAt,
    Optional<UserId> deletedBy) {

  public AuditTrail {
    Objects.requireNonNull(createdAt, "createdAt must not be null");
    Objects.requireNonNull(createdBy, "createdBy must not be null");
    Objects.requireNonNull(updatedAt, "updatedAt must not be null");
    Objects.requireNonNull(updatedBy, "updatedBy must not be null");
    Objects.requireNonNull(deletedAt, "deletedAt must not be null");
    Objects.requireNonNull(deletedBy, "deletedBy must not be null");
    if (deletedBy.isPresent() && deletedAt.isEmpty()) {
      throw new IllegalArgumentException("deletedBy must not be present without deletedAt");
    }
  }

  /** The trail of an aggregate {@code by} creates at {@code at}, which is also its last write. */
  public static AuditTrail created(Instant at, UserId by) {
    Objects.requireNonNull(by, "by must not be null");
    return new AuditTrail(
        at, Optional.of(by), at, Optional.of(by), Optional.empty(), Optional.empty());
  }
}
