--liquibase formatted sql

--changeset decasamerlo:005-create-prescription
CREATE TABLE prescription (
  id uuid NOT NULL,
  pharmacy_id uuid NOT NULL,
  registered_at timestamptz NOT NULL,
  registered_by uuid NOT NULL,
  CONSTRAINT prescription_pkey PRIMARY KEY (id),
  -- Lets a foreign key reference (pharmacy_id, id), so that a row can point
  -- only at a prescription of its own pharmacy (ADR 0003).
  CONSTRAINT prescription_pharmacy_id_id_key UNIQUE (pharmacy_id, id),
  -- References app_user_pharmacy_id_id_key, so that a prescription can point
  -- only at a user of its own pharmacy (ADR 0003, ADR 0009).
  CONSTRAINT fk_prescription_pharmacy_id_registered_by
    FOREIGN KEY (pharmacy_id, registered_by) REFERENCES app_user (pharmacy_id, id)
);

-- SELECT beside INSERT: the app stores a row whose id it assigned, and JPA
-- reads a row by that id before it inserts it.
GRANT SELECT, INSERT ON prescription TO ampolatech_app;
