--liquibase formatted sql

--changeset decasamerlo:004-create-app-order
-- "order" is reserved in PostgreSQL, hence the app_ prefix
-- (docs/conventions/database-naming.md).
CREATE TABLE app_order (
  id uuid NOT NULL,
  pharmacy_id uuid NOT NULL,
  patient_name text NOT NULL,
  doctor_name text NOT NULL,
  registered_at timestamptz NOT NULL,
  registered_by uuid NOT NULL,
  CONSTRAINT app_order_pkey PRIMARY KEY (id),
  -- References app_user_pharmacy_id_id_key, so that an order can point only
  -- at a user of its own pharmacy (ADR 0003, ADR 0009).
  CONSTRAINT fk_app_order_pharmacy_id_registered_by
    FOREIGN KEY (pharmacy_id, registered_by) REFERENCES app_user (pharmacy_id, id),
  -- Order refuses a blank patient's or doctor's name. The class lists what
  -- Java's String.isBlank counts as whitespace, rather than [:space:], whose
  -- members vary by locale.
  CONSTRAINT app_order_patient_name_check CHECK (
    patient_name ~ '[^\u0009-\u000D\u001C-\u0020\u1680\u2000-\u2006\u2008-\u200A\u2028\u2029\u205F\u3000]'
  ),
  CONSTRAINT app_order_doctor_name_check CHECK (
    doctor_name ~ '[^\u0009-\u000D\u001C-\u0020\u1680\u2000-\u2006\u2008-\u200A\u2028\u2029\u205F\u3000]'
  )
);

GRANT SELECT ON app_order TO ampolatech_app;
