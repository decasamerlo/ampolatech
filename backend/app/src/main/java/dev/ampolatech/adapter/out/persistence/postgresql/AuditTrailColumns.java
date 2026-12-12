package dev.ampolatech.adapter.out.persistence.postgresql;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.time.Instant;
import java.util.UUID;

/**
 * The six audit columns of an aggregate's root table, named here once for every entity that holds
 * them, {@code @Embedded} (docs/conventions/database-naming.md). An actor column is null when no
 * user did what it records.
 */
@Embeddable
record AuditTrailColumns(
    @Column(name = "created_at", nullable = false) Instant createdAt,
    @Column(name = "created_by", nullable = true) UUID createdBy,
    @Column(name = "updated_at", nullable = false) Instant updatedAt,
    @Column(name = "updated_by", nullable = true) UUID updatedBy,
    @Column(name = "deleted_at", nullable = true) Instant deletedAt,
    @Column(name = "deleted_by", nullable = true) UUID deletedBy) {}
