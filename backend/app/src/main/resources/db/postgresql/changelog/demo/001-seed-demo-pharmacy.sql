--liquibase formatted sql

--changeset decasamerlo:demo-001-seed-demo-pharmacy
-- A demo pharmacy and its user, whom the demo sign-in signs everyone in as.
-- Their ids and the user's roles are the demo sign-in's, which the local and
-- demo profiles, the two that run this seed, pass in as changelog parameters.
-- The roles come comma-separated, a row each, trimmed as Spring trims each
-- role it binds.
-- No user wrote either row, so their audit trails name no user.
INSERT INTO pharmacy (id, name, created_at, updated_at)
VALUES ('${demo-pharmacy-id}', 'Farmácia Exemplo', now(), now());

INSERT INTO app_user (id, pharmacy_id, name, created_at, updated_at)
VALUES ('${demo-user-id}', '${demo-pharmacy-id}', 'Joana Exemplo', now(), now());

INSERT INTO app_user_role (pharmacy_id, user_id, role)
SELECT '${demo-pharmacy-id}', '${demo-user-id}', trim(role)
FROM unnest(string_to_array('${demo-roles}', ',')) AS role;
