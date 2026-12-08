--liquibase formatted sql

--changeset decasamerlo:007-add-app-order-prescription-id
-- The prescription an order was registered from, if any: an order needs
-- none.
ALTER TABLE app_order ADD COLUMN prescription_id uuid;

-- References prescription_pharmacy_id_id_key, so that an order can point
-- only at a prescription of its own pharmacy (ADR 0003, ADR 0009). A row
-- with no prescription_id passes it, as a foreign key with a null column
-- does by default (MATCH SIMPLE).
ALTER TABLE app_order
  ADD CONSTRAINT fk_app_order_pharmacy_id_prescription_id
  FOREIGN KEY (pharmacy_id, prescription_id) REFERENCES prescription (pharmacy_id, id);

-- INSERT beside the SELECT 004 granted: the app stores an order whose id
-- it assigned, and JPA reads a row by that id before it inserts it.
GRANT INSERT ON app_order TO ampolatech_app;
