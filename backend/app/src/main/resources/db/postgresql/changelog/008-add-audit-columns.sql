--liquibase formatted sql

--changeset decasamerlo:008-add-audit-columns
-- The audit trail of each aggregate, on its root's table
-- (docs/conventions/database-naming.md). The application service fills every
-- column, so none has a DEFAULT. An actor column is null when no user did
-- what it records, and a check on each table refuses a deleted_by with no
-- deleted_at. app_order and prescription have their created pair from 004
-- and 005, with created_by NOT NULL, since a user registers each.

ALTER TABLE pharmacy
  ADD COLUMN created_at timestamptz NOT NULL,
  ADD COLUMN created_by uuid,
  ADD COLUMN updated_at timestamptz NOT NULL,
  ADD COLUMN updated_by uuid,
  ADD COLUMN deleted_at timestamptz,
  ADD COLUMN deleted_by uuid,
  -- A pharmacy has no pharmacy_id: its own id is the pharmacy whose user
  -- each actor column names (ADR 0003, ADR 0009).
  ADD CONSTRAINT fk_pharmacy_id_created_by
    FOREIGN KEY (id, created_by) REFERENCES app_user (pharmacy_id, id),
  ADD CONSTRAINT fk_pharmacy_id_updated_by
    FOREIGN KEY (id, updated_by) REFERENCES app_user (pharmacy_id, id),
  ADD CONSTRAINT fk_pharmacy_id_deleted_by
    FOREIGN KEY (id, deleted_by) REFERENCES app_user (pharmacy_id, id),
  ADD CONSTRAINT pharmacy_deleted_by_check
    CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL);

ALTER TABLE app_user
  ADD COLUMN created_at timestamptz NOT NULL,
  ADD COLUMN created_by uuid,
  ADD COLUMN updated_at timestamptz NOT NULL,
  ADD COLUMN updated_by uuid,
  ADD COLUMN deleted_at timestamptz,
  ADD COLUMN deleted_by uuid,
  -- References app_user_pharmacy_id_id_key, so that each actor column
  -- names only a user of the row's own pharmacy (ADR 0003, ADR 0009).
  ADD CONSTRAINT fk_app_user_pharmacy_id_created_by
    FOREIGN KEY (pharmacy_id, created_by) REFERENCES app_user (pharmacy_id, id),
  ADD CONSTRAINT fk_app_user_pharmacy_id_updated_by
    FOREIGN KEY (pharmacy_id, updated_by) REFERENCES app_user (pharmacy_id, id),
  ADD CONSTRAINT fk_app_user_pharmacy_id_deleted_by
    FOREIGN KEY (pharmacy_id, deleted_by) REFERENCES app_user (pharmacy_id, id),
  ADD CONSTRAINT app_user_deleted_by_check
    CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL);

ALTER TABLE app_order
  ADD COLUMN updated_at timestamptz NOT NULL,
  ADD COLUMN updated_by uuid,
  ADD COLUMN deleted_at timestamptz,
  ADD COLUMN deleted_by uuid,
  -- References app_user_pharmacy_id_id_key, so that each actor column
  -- names only a user of the row's own pharmacy (ADR 0003, ADR 0009).
  ADD CONSTRAINT fk_app_order_pharmacy_id_updated_by
    FOREIGN KEY (pharmacy_id, updated_by) REFERENCES app_user (pharmacy_id, id),
  ADD CONSTRAINT fk_app_order_pharmacy_id_deleted_by
    FOREIGN KEY (pharmacy_id, deleted_by) REFERENCES app_user (pharmacy_id, id),
  ADD CONSTRAINT app_order_deleted_by_check
    CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL);

ALTER TABLE prescription
  ADD COLUMN updated_at timestamptz NOT NULL,
  ADD COLUMN updated_by uuid,
  ADD COLUMN deleted_at timestamptz,
  ADD COLUMN deleted_by uuid,
  -- References app_user_pharmacy_id_id_key, so that each actor column
  -- names only a user of the row's own pharmacy (ADR 0003, ADR 0009).
  ADD CONSTRAINT fk_prescription_pharmacy_id_updated_by
    FOREIGN KEY (pharmacy_id, updated_by) REFERENCES app_user (pharmacy_id, id),
  ADD CONSTRAINT fk_prescription_pharmacy_id_deleted_by
    FOREIGN KEY (pharmacy_id, deleted_by) REFERENCES app_user (pharmacy_id, id),
  ADD CONSTRAINT prescription_deleted_by_check
    CHECK (deleted_by IS NULL OR deleted_at IS NOT NULL);
