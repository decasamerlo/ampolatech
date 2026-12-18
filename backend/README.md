# AmpolaTech backend

Java 25 and Spring Boot 4, in a hexagonal layout ([ADR 0002](../docs/adr/0002-stack.md)).

## Set up a machine

Install Docker and [mise](https://mise.jdx.dev), then run `mise install` at the repository root: it installs the Java 25 that `mise.toml` names, at the build `mise.lock` pins. With mise activated in your shell, `./gradlew` finds that Java; otherwise run it as `mise exec -- ./gradlew`.

## Run it locally

The whole app, the backend among it, runs from the repository root ([README.md](../README.md)). The demo pharmacy and sales agent the `local` profile seeds come from `db/postgresql/changelog/db.changelog-demo.yaml`.

The `local` profile is the one that runs on a developer's machine: it holds the repository's own passwords for Compose's PostgreSQL. The `demo` profile runs the same demo data and demo sign-in on a server, reading the URL from the environment and the passwords from files in `/run/secrets/` (`application-demo.yml`); with no such folder it refuses to start. Under any other profile the database comes from the environment, and nothing signs anyone in. To run the backend outside Docker, start only the database and run the app under `local`:

```bash
docker compose up -d postgres
cd backend
SPRING_PROFILES_ACTIVE=local ./gradlew :app:bootRun
```

The local profile connects to PostgreSQL on the port Compose publishes it on, since both read `AMPOLATECH_POSTGRES_PORT`.

Every schema change takes a new changeset ([ADR 0016](../docs/adr/0016-one-virtual-machine-behind-caddy.md)): a changeset that ran is never edited, moved or deleted, its comments included. Liquibase's checksum covers a comment too, so an edit to one alone stops the start on "Validation Failed", and a moved changeset runs again, and fails. `scripts/check-changesets.sh` refuses a commit that changes a changeset `main` holds, in the pre-push hook and in CI; a changeset a pull request adds stays free to change until it merges. An include line `main`'s changelog YAML holds is never changed or removed either, since the path is part of each changeset's identity; review holds that, and the script reads the SQL files alone. A rewrite made on purpose takes a `Rewrites-Changesets:` line in the commit message ([git.md](../docs/conventions/git.md)), and changes no database: one that ran the old changesets starts again from empty, as [README.md](../README.md) says.

## Build and test

From `backend/`:

```bash
./gradlew build                                             # every module, every test and the format check
./gradlew spotlessApply                                     # format the Java with google-java-format
./gradlew :app:test --tests 'dev.ampolatech.SignedInUserTest'   # one test class
```

The tests start PostgreSQL with Testcontainers on a random port, so they need Docker running but no free port.

The build generates the web adapter's interfaces and models from the API's spec, `api/openapi.yaml` ([ADR 0006](../docs/adr/0006-openapi-contract-first.md)), into `app/build/generated/openapi/`. None of it is committed.

An editor formats the way the build checks when it runs google-java-format's command line, at the version in `gradle/libs.versions.toml` and with its default options.

## Modules

| Module | Holds |
| --- | --- |
| `core` | The domain types, the ports and the application services, in Java that uses no framework. `app`'s `ApplicationServiceConfiguration` builds the services as beans. |
| `app` | The Spring Boot entry point and its configuration, the adapters (the controllers, the demo sign-in, the Spring Data JPA repositories and the media type detector), and the Liquibase SQL changelogs. `ArchitectureTest` checks what each layer may use, in both modules. |

[ADR 0007](../docs/adr/0007-backend-modules.md) says why there are two, and [hexagonal.md](../docs/conventions/hexagonal.md) where code goes in each.

## Database roles

`postgres/initdb/create-roles.sh` creates the owner role, which Liquibase connects as, and the runtime role the app connects as, the first time PostgreSQL starts on an empty volume ([ADR 0003](../docs/adr/0003-one-instance-for-all-pharmacies.md)). Its header says what each may do. Docker Compose mounts the whole folder, and the tests copy the script into their container, so both run against the same roles. Before it, `postgres/initdb/00-read-role-passwords.sh` reads the two roles' passwords, each from its variable or from the file its `_FILE` variable names, and stops the first start when one is empty; the tests set the variables themselves.
