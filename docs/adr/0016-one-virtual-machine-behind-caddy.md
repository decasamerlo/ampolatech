# One virtual machine runs AmpolaTech behind Caddy, with its database passwords kept on it

[ADR 0001](0001-hosted-web-app.md) says AmpolaTech is a web app hosted in the cloud, and no more. So where it runs, who creates its two database roles there ([ADR 0003](0003-one-instance-for-all-pharmacies.md)), where their passwords live, and how the demo sign-in reaches a server are decided once, before the first deploy, #245. The first server is a trial that holds demo data alone, so two choices below hold only until the first pharmacy's real data goes in, and name that as their trigger.

## Where it runs

- **One virtual machine runs the Compose stack**, with PostgreSQL in a container on the machine's disk. A backup kept outside the host, and a restore tested from it, are part of the deploy (#245), not a later step.
- **The providers, in order**, on an account the author holds personally, on Pay As You Go from day one, with compartment quotas that keep its A1 servers, disks and volume backups inside the free limits, and a budget that emails the author when spending starts:
  1. **Oracle's Always Free A1** in São Paulo: 12 GB, Arm. Oracle's [FAQ](https://www.oracle.com/cloud/free/faq/) says its free trials "are not available to individual customer accounts in Brazil", so only a sign-up shows whether this one opens. [hosting-oci-free-tier.md](../research/hosting-oci-free-tier.md) weighs it as the first host, and predates that line of the FAQ, updated 2026-12-14.
  2. **Amazon EC2 `t4g.small`** in São Paulo, if Oracle gives no A1 server: 2 GB, Arm, free until 2027-12-31 on Amazon's Paid plan, with a billing alert on the account.
  3. **A paid server of 4 GB or more** in Brazil, if neither is enough, chosen then from prices read then.
- **The server runs Ubuntu**, which itself leaves free the uid *The passwords* gives the files.
- **It has at least 2 GB of memory, and 4 GB is recommended, with the backend's heap set explicitly.** The backend's image sets no heap, so the JVM takes a quarter of the memory it sees, and with that default a 50 MB upload in a 1 GB container fails with `OutOfMemoryError`. The memory was probed on x86-64, none on Arm, which all three providers run.
- **Its disk grows with the prescription files**, which the database stores at up to 10 MB each. A disk size rests on an assumed number of files a month, which only the pharmacy knows.

**The trigger to revisit the shape**: a managed PostgreSQL is weighed again before the first pharmacy's real data goes in. Probed on stock PostgreSQL with an admin shaped like a managed service's, and on no managed service: beyond its price, it runs no init hook, so nothing runs `create-roles.sh` there, and its admin is no superuser, so the script's `ALTER DATABASE … OWNER TO` fails with SQLSTATE 42501 unless `GRANT ampolatech_owner TO CURRENT_USER` runs before it. The move to one is a `pg_dump -Fc` on this server, the two roles made on the target with the script's statements and that `GRANT`, then `pg_restore --no-owner --role=ampolatech_owner`. Two traps:

- `--no-owner` alone, or `--no-acl`, exits 0, and the next migration or the app then fails.
- A PostgreSQL 16 target makes `pg_restore` exit 1, on a setting a newer dump carries, `transaction_timeout`, though the data comes out right.

## Who creates the roles

- **`create-roles.sh` creates the two roles on the server**, as it does locally and in the tests: the postgres image runs it once, on the first start on an empty volume.
- **A first start that fails inside the script leaves a database with no roles.** The volume then holds no data yet, so it is removed and the stack started again.
- **A later change, such as a new password or a new role, is SQL a person runs as the superuser**, from [the server's runbook](../runbooks/server.md). Terraform's PostgreSQL provider is the direction for later, with no work now.

## The passwords

- **They are generated on the server when it is set up, and kept only there**: no copy in git, encrypted or not. The two roles' passwords differ.
- **A lost server loses them at no cost.** A dump holds neither roles nor passwords, so a restore makes the roles again, with new ones.
- **They reach the containers as files, through Compose's `secrets:`**, never as environment variables, which `docker inspect` prints:
  - the backend reads both through `spring.config.import=configtree:`, from files named `spring.datasource.password` and `spring.liquibase.password`;
  - the postgres image reads the superuser's from `POSTGRES_PASSWORD_FILE`;
  - the two roles' passwords take one more init file, not executable, so the entrypoint sources it before `create-roles.sh`. It calls the entrypoint's `file_env` for `AMPOLATECH_OWNER_PASSWORD` and `AMPOLATECH_APP_PASSWORD`.
- **The files belong to uid 999, at mode 400**, since both containers run as uid 999, and Compose ignores `uid`, `gid` and `mode` on a secret that comes from a file. `backend/Dockerfile` writes the number out, rather than leaving it to `useradd --system`. Linux compares the number alone, so no other account may hold it, and the set-up reserves it with a system account that can't log in. Canonical's own images of Ubuntu 24.04 and 26.04 leave it free, but Oracle's agent, preinstalled on Oracle's Ubuntu image, makes an account, `ocarun`, that takes it, so the set-up moves that account first; Oracle Linux 9 and 10 and Amazon Linux 2023 give it to a system service.

**A known limit**: the app runs Liquibase at its start, so its process holds the owner's password beside its own. Migrations in a container of their own are #247, `deferred`, revisited before the first pharmacy's real data goes in.

## Schema changes

**From the first deploy on, every schema change takes a new changeset**, on the trial's database too, although that database is wiped before real use. Liquibase refuses to start on a database where a changeset that already ran has changed, so an edit in place would mean wiping the trial's data at each schema change [reasoned, unverified].

## The demo sign-in on the server

[ADR 0004](0004-google-sign-in.md) ran the demo sign-in under the local profile alone, and #2's story 26 has it refuse any other "so that it can never reach a deployed environment". Until the Google sign-in exists, this ADR makes an exception, in two steps:

1. **The author alone.** The server runs the demo sign-in with demo data, published on `127.0.0.1` and reached only through an SSH tunnel. It runs a profile of its own, `demo`: with no password files, `demo` refuses to start, where `local` would try the repository's own passwords. `DemoSignInGuard` accepts `demo` alone as it accepts `local` alone, and refuses either beside another profile.
2. **Then the pharmacy**, in #246. The app is reached at a public address, behind one shared password, long and generated, that the browser asks for. The staff use invented names. The database is wiped, `docker compose down -v`, once the Google sign-in is in place and before real use.

The sign-in slice takes `demo` off the server.

## TLS and the address

- **TLS ends at Caddy, in front of the existing nginx** ([ADR 0008](0008-nginx-serves-the-web-app.md)). Caddy gets and renews the certificate, and asks for the trial's shared password. It lands with #246, and `web/nginx.conf` stays as it is, as probed with Caddy's internal certificate authority, not a public certificate.
- **Before the Google sign-in, nginx passes Caddy's scheme on.** `web/nginx.conf` sets `X-Forwarded-Proto` to its own `$scheme`, which is `http` behind Caddy. That change is the sign-in slice's.
- **A public address needs a domain name**, which the author registers: Google's sign-in refuses a raw IP address.

## Considered options

- **A virtual machine beside a managed PostgreSQL**, or **a container platform with one.** Each costs more a month, and the second stops Compose being the deploy.
- **A script that reconciles the roles at each deploy.** The repository would write and keep it, while a password change is rare and the author's to set off.
- **The passwords as environment variables, encrypted in this repository, or in a provider's secret store.** The first shows in `docker inspect`, the second keeps the ciphertext public for good, and the third ties the deploy to one provider.
- **The `local` profile on the server**, a misleading name there, or **no app on the server until the sign-in exists**, which leaves the server, the deploy and the backups untested until then.
- **A link open to anyone for the pharmacy's trial.** A stranger could list every order, open the prescription files and fill the disk.
- **TLS ending at nginx with its ACME module, or at the provider's load balancer.** The first needs a second nginx configuration, since the same file runs on the developer's machine, and the second ties HTTPS to the provider.

The options weighed, what the probes found and each trigger are in #42's closing comment.
