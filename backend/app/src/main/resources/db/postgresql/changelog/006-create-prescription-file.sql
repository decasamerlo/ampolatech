--liquibase formatted sql

--changeset decasamerlo:006-create-prescription-file
-- The files of a prescription, one row each. position is the file's place
-- among them, counting from 0.
CREATE TABLE prescription_file (
  pharmacy_id uuid NOT NULL,
  prescription_id uuid NOT NULL,
  position integer NOT NULL,
  name text NOT NULL,
  media_type text NOT NULL,
  content bytea NOT NULL,
  CONSTRAINT prescription_file_pkey PRIMARY KEY (prescription_id, position),
  -- References prescription_pharmacy_id_id_key, so that a row can point only
  -- at a prescription of its own pharmacy (ADR 0003, ADR 0009).
  CONSTRAINT fk_prescription_file_pharmacy_id_prescription_id
    FOREIGN KEY (pharmacy_id, prescription_id) REFERENCES prescription (pharmacy_id, id),
  CONSTRAINT prescription_file_position_check CHECK (position >= 0),
  -- PrescriptionFile refuses a blank name. The class lists what Java's
  -- String.isBlank counts as whitespace, rather than [:space:], whose members
  -- vary by locale.
  CONSTRAINT prescription_file_name_check CHECK (
    name ~ '[^\u0009-\u000D\u001C-\u0020\u1680\u2000-\u2006\u2008-\u200A\u2028\u2029\u205F\u3000]'
  ),
  -- FileContent refuses a content with no bytes.
  CONSTRAINT prescription_file_content_check CHECK (octet_length(content) > 0)
);

-- SELECT beside INSERT, as on prescription.
GRANT SELECT, INSERT ON prescription_file TO ampolatech_app;
