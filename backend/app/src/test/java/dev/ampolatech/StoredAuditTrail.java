package dev.ampolatech;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * The six audit columns of a row of an aggregate's root table, read as the database's owner, since
 * no endpoint shows them. A null column reads as an empty {@code Optional}.
 */
record StoredAuditTrail(
    Instant createdAt,
    Optional<UUID> createdBy,
    Instant updatedAt,
    Optional<UUID> updatedBy,
    Optional<Instant> deletedAt,
    Optional<UUID> deletedBy) {

  /** The trail of a row a user wrote at {@code at}, never deleted. */
  static StoredAuditTrail writtenBy(UUID userId, Instant at) {
    return new StoredAuditTrail(
        at, Optional.of(userId), at, Optional.of(userId), Optional.empty(), Optional.empty());
  }

  /** The trail of the row of {@code table} whose id is {@code id}. */
  static StoredAuditTrail of(String table, UUID id) {
    return TestDatabase.owner()
        .sql(
            """
            SELECT created_at, created_by, updated_at, updated_by, deleted_at, deleted_by
            FROM %s
            WHERE id = ?
            """
                .formatted(table))
        .param(id)
        .query((row, rowNumber) ->
            new StoredAuditTrail(
                row.getObject("created_at", OffsetDateTime.class).toInstant(),
                Optional.ofNullable(row.getObject("created_by", UUID.class)),
                row.getObject("updated_at", OffsetDateTime.class).toInstant(),
                Optional.ofNullable(row.getObject("updated_by", UUID.class)),
                Optional.ofNullable(row.getObject("deleted_at", OffsetDateTime.class))
                    .map(OffsetDateTime::toInstant),
                Optional.ofNullable(row.getObject("deleted_by", UUID.class))))
        .single();
  }
}
