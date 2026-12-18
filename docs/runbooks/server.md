# The server

How AmpolaTech's first server is set up and run: a trial that holds demo data alone, which the author reaches through an SSH tunnel ([ADR 0016](../adr/0016-one-virtual-machine-behind-caddy.md)). Each step here is the author's; an agent may help in that session.

On the server, every command runs as root from the clone, after `sudo -i` and `cd /opt/ampolatech`. Every `docker compose` command names `-f compose.server.yaml`: a plain one in the clone reads `compose.yaml`, the local demo.

What the server holds:

- **The clone** of this public repository at `/opt/ampolatech`, checked out at the commit whose images run, with that version in `/opt/ampolatech/.env` as `AMPOLATECH_IMAGE_TAG`.
- **The three passwords** in `/etc/ampolatech/secrets/`, each owned by uid 999 at mode 400, never in git, an image or `docker inspect`.
- **The stack** of [`compose.server.yaml`](../../compose.server.yaml), on the images the publish workflow pushed to GHCR.
- **The backup**: a nightly dump uploaded to Oracle Object Storage ([`server/`](../../server/)).
- **The journal**, which keeps every container's lines, at most 4 GB.

## Set up the server

### The account

The Oracle account is on Pay As You Go from day one. Compartment quotas hold its usage inside the Always Free limits, as Oracle suggests ([Always Free Resources](https://docs.oracle.com/en-us/iaas/Content/FreeTier/freetier_topic-Always_Free_Resources.htm)), so nothing is billed by accident:

- 2 OCPUs and 12 GB of A1;
- 200 GB of block storage;
- five volume backups.

### The instance

1. **Create one A1 instance of 2 OCPUs and 12 GB in São Paulo**, from Ubuntu 24.04, with the boot volume at Oracle's default of 50 GB. Paste your SSH public key.
2. **An "out of host capacity" answer is retried over several days.** São Paulo has one availability domain, so there is none to fall back to. Only then turn to Amazon EC2 `t4g.small` in São Paulo, on an account with a billing alert; then to a paid server of 4 GB or more in Brazil.
3. **The security list opens SSH alone**, port 22. Ports 80 and 443 open with the public address (#246).
4. **UFW stays off.** Docker bypasses host firewall tools such as UFW ([hosting-oci-free-tier.md](../research/hosting-oci-free-tier.md)).

### Docker

Install Docker Engine and its Compose plugin from Docker's apt repository, as [Docker's Ubuntu page](https://docs.docker.com/engine/install/ubuntu/) says:

```bash
apt-get update && apt-get install -y ca-certificates curl git tzdata
install -m 0755 -d /etc/apt/keyrings
curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu $(. /etc/os-release && echo "$VERSION_CODENAME") stable" \
  > /etc/apt/sources.list.d/docker.list
apt-get update && apt-get install -y docker-ce docker-ce-cli containerd.io docker-compose-plugin
docker version --format '{{.Server.Version}}'
```

The version must be 28.0.0 or newer: an older Engine lets a host on the server's own network segment reach a port published on `127.0.0.1` ([Docker's port publishing page](https://docs.docker.com/engine/network/port-publishing/)).

### The clone and its version

The version is the newest one the publish workflow released: its git tag, such as `v0.1.0`, and both images' tag.

```bash
git clone https://github.com/decasamerlo/ampolatech.git /opt/ampolatech
cd /opt/ampolatech
git checkout v0.1.0
echo 'AMPOLATECH_IMAGE_TAG=v0.1.0' > .env
```

Compose reads `.env` from the clone on each command, the backup's included, and git ignores it. The backup's timer needs `tzdata`, installed with Docker above, for its time zone.

### The passwords

The backend's and PostgreSQL's images both run as uid 999, so the files belong to that number. No other account on the server may hold it: one that does could read the files.

1. **Check that uid 999 is free**: `getent passwd 999` prints nothing. Ubuntu 24.04's cloud image leaves it free, and gives gid 999 to `systemd-journal`, which the files' mode leaves no access.
2. **Reserve it**, with an account that can't log in: `useradd --system --uid 999 --user-group --no-create-home --shell /usr/sbin/nologin ampolatech`.
3. **Make the three files**, each a new random password:

   ```bash
   install -d -m 700 /etc/ampolatech/secrets
   cd /etc/ampolatech/secrets
   for f in postgres-password ampolatech-owner-password ampolatech-app-password; do
     head -c 24 /dev/urandom | base64 | tr -d '+/=\n' > "$f"
   done
   chown 999 ./* && chmod 400 ./*
   cd /opt/ampolatech
   ```

### The journal

```bash
install -D -m 644 server/journald.conf /etc/systemd/journald.conf.d/zz-ampolatech.conf
systemctl restart systemd-journald
```

Its name must sort after Ubuntu's `syslog.conf` ([`server/journald.conf`](../../server/journald.conf) says why).

### Start the stack

```bash
docker compose -f compose.server.yaml up -d --wait
```

It pulls the images, makes the two roles on the first start (`backend/postgres/initdb/`), and exits 0 once all three services are healthy. An exit 1 that names PostgreSQL unhealthy is a first start that failed: see *Recover from a first start that failed*. Then open the tunnel and check that the app answers.

### The backup

The server uploads a dump each night to a bucket it can write to and nothing more. In Oracle's console, in the server's compartment:

1. **A bucket**, `ampolatech-backups`, private.
2. **A lifecycle rule on it that deletes each object 30 days after it was written**, and the policy the rule needs, in the root compartment ([lifecycle policies](https://docs.oracle.com/en-us/iaas/Content/Object/Tasks/usinglifecyclepolicies.htm)):

   ```text
   Allow service objectstorage-sa-saopaulo-1 to manage object-family in compartment <compartment>
   ```

3. **A dynamic group**, `ampolatech-server`, whose matching rule names the instance alone: `instance.id = '<the instance's OCID>'` [reasoned, unverified].
4. **A policy that lets the group create objects in that bucket and do nothing else**, the shape Oracle gives for write-once access ([common policies](https://docs.oracle.com/en-us/iaas/Content/Identity/policiescommon/commonpolicies.htm)):

   ```text
   Allow dynamic-group ampolatech-server to manage objects in compartment <compartment> where all {target.bucket.name = 'ampolatech-backups', request.permission = 'OBJECT_CREATE'}
   ```

   The server holds no API key, and can't read, overwrite or delete a dump.

On the server, the CLI, the bucket's settings and the timer:

```bash
apt-get install -y python3-venv
python3 -m venv /opt/oci-cli && /opt/oci-cli/bin/pip install oci-cli==3.99.0
printf 'AMPOLATECH_BACKUP_NAMESPACE=%s\nAMPOLATECH_BACKUP_BUCKET=ampolatech-backups\n' '<namespace>' > /etc/ampolatech/backup.env
install -m 644 server/ampolatech-backup.service server/ampolatech-backup.timer /etc/systemd/system/
systemctl daemon-reload && systemctl enable --now ampolatech-backup.timer
systemctl start ampolatech-backup.service && journalctl -u ampolatech-backup.service -n 20
```

The namespace is on the tenancy's page in the console. The first run uploads a dump. Then check on the server, as its instance principal, that reading, overwriting and deleting that dump are each refused, with the dump's name from *Check the backup*:

```bash
oci() { /opt/oci-cli/bin/oci --auth instance_principal "$@"; }
. /etc/ampolatech/backup.env
b=(--namespace "$AMPOLATECH_BACKUP_NAMESPACE" --bucket-name "$AMPOLATECH_BACKUP_BUCKET" --name <dump>)
oci os object get "${b[@]}" --file /var/tmp/probe.dump
oci os object put "${b[@]}" --file /etc/hostname --no-multipart
oci os object delete "${b[@]}" --force
```

Each of the three ends in an error that names a missing authorization or a missing object, and the dump stays in the bucket [reasoned, unverified]: a stand-in for Oracle's storage refused all three.

[`server/ampolatech-backup.sh`](../../server/ampolatech-backup.sh) uploads from a file, with `--no-multipart`, under a name of its own: under `OBJECT_CREATE` alone, a stand-in for Oracle's storage refused a multipart upload and a name that exists. The lifecycle rule counts a dump's age, not how many there are, so 30 days after the last night that worked the bucket is empty, and nothing warns of a failed night: *Check the backup* reads the latest dump's date.

### The alarms

In Oracle's console:

1. **A Notifications topic** with an email subscription to your address, confirmed from the email Oracle sends.
2. **An alarm when the instance leaves the running state**, and **one when `MemoryUtilization` stays above 90 % for 5 minutes**, each sending to the topic. What Oracle charges for them is [reasoned, unverified].
3. **Stop the instance once from the console**, check that the email arrives, and start it again: the stack comes back by its restart policy.

## Open the tunnel

From your own machine:

```bash
ssh -N -L 8180:127.0.0.1:8080 ubuntu@<server>
```

Then open <http://localhost:8180>. The example listens on 8180, since the local demo takes 8081 (`compose.yaml`). Ubuntu 24.04's default sshd allows the forward.

## Change a role's password

For `ampolatech_app` or `ampolatech_owner`, in this order:

```bash
role=ampolatech_app file=ampolatech-app-password
new=$(head -c 24 /dev/urandom | base64 | tr -d '+/=\n')
printf "ALTER ROLE %s PASSWORD '%s';\n" "$role" "$new" \
  | docker compose -f compose.server.yaml exec -T postgres psql -U postgres -v ON_ERROR_STOP=1
printf '%s' "$new" > "/etc/ampolatech/secrets/$file"
docker compose -f compose.server.yaml restart backend
```

- **The statement goes through standard input**, since a password in the command's arguments shows in `docker events`.
- **After the `ALTER ROLE` alone, the app answers on its open connections and fails once they close.**
- **Only the restart makes the backend read the new file**: `up -d` doesn't recreate it for a changed file.
- **The superuser's file is read only on the first start on an empty volume.** A changed file and a restarted PostgreSQL change nothing; its password changes through `ALTER ROLE postgres` and the file together.

## Check the backup

**Take a dump by hand**: `systemctl start ampolatech-backup.service`, then `journalctl -u ampolatech-backup.service -n 20`.

**Read the latest dump's date** with your own login, from your machine, since the server can't list the bucket: the console's bucket page, or `oci os object list --namespace <namespace> --bucket-name ampolatech-backups --all --query 'data[-1].name'` [reasoned, unverified], since each name carries its time in UTC and the list comes sorted by name.

## Restore a dump

1. **Download the dump with your own login**, from the console or with `oci os object get`, and copy it to the server with `scp`.
2. **Start from an empty volume, with three newly generated passwords.** On the same server, `docker compose -f compose.server.yaml down -v` and the files made again (*The passwords*); a new server is set up as above, to the stack's start.
3. **Start PostgreSQL alone**, so `create-roles.sh` makes the roles: `docker compose -f compose.server.yaml up -d --wait postgres`.
4. **Restore**: `docker compose -f compose.server.yaml exec -T postgres pg_restore -U postgres -d ampolatech --exit-on-error < <dump>`, which exits 0.
5. **Start the rest**: `docker compose -f compose.server.yaml up -d --wait`. Liquibase's update summary in the backend's log reads `Run: 0`, and an order registered before the dump is listed, its prescription file reading back.

The traps:

- **With the whole stack started first**, the same command without `--exit-on-error` gives 38 errors and a mixed database, on which the backend starts with no error. To put it right, stop the backend and run `pg_restore --clean --if-exists --exit-on-error`.
- **With no roles**, `pg_restore` exits 1, on `role "ampolatech_owner" does not exist`.
- **A dump made before an applied changeset was edited** restores with exit 0, and the edited version then refuses to start.
- **`--no-owner --role=ampolatech_owner`**, which ADR 0016 gives for a move to a managed PostgreSQL, isn't needed here.

## Recover from a first start that failed

The signs:

- `up -d --wait` exits 1, naming PostgreSQL unhealthy: its healthcheck requires both roles, and a first start that failed inside the init restarts with "Skipping initialization" and none;
- the backend restarts on `password authentication failed` while PostgreSQL is healthy.

Check the roles: `docker compose -f compose.server.yaml exec -T postgres psql -U postgres -Atc "SELECT rolname FROM pg_roles WHERE rolname LIKE 'ampolatech%'"`. PostgreSQL's log names the cause, such as a password file that is empty or not owned by 999: `journalctl CONTAINER_NAME=ampolatech-postgres-1`.

Fix the cause, then remove the volume, which holds no data yet, and start again:

```bash
docker compose -f compose.server.yaml down -v
docker compose -f compose.server.yaml up -d --wait
```

Fixing the files and running `up -d` again leaves the roles missing: the init runs only on an empty volume.

## Wipe the demo data

```bash
docker compose -f compose.server.yaml down -v
docker compose -f compose.server.yaml up -d --wait
```

The same password files make the roles again, and the demo pharmacy is seeded again. The dumps in the bucket are untouched.

## Put a new version on the server, or go back

Each version is a git tag, and both images carry it. To move to another one, newer or older:

```bash
git fetch --tags
git checkout v0.2.0
echo 'AMPOLATECH_IMAGE_TAG=v0.2.0' > .env
docker compose -f compose.server.yaml pull
docker compose -f compose.server.yaml up -d --wait
```

The clone moves with the images, since the stack mounts `backend/postgres/initdb` from it. The backend runs Liquibase as it starts. An older version starts on a database with one changeset more when that changeset only adds, such as a nullable column; one that drops or renames what the older version reads leaves it failing [reasoned, unverified], and a restore of a dump made before the change goes back instead.

## Read the logs

```bash
journalctl CONTAINER_NAME=ampolatech-backend-1 --since today
journalctl --disk-usage
```

The container's name stays the same across deploys, so the journal holds the lines of the containers a deploy replaced, where `docker compose logs` shows the current container's alone. The other two are `ampolatech-postgres-1` and `ampolatech-web-1`.

## Recover from a full disk

PostgreSQL exits on a full disk, and the restart policy starts it again once there is room. The journal takes 4 GB at most; on a full disk it stops growing and deletes nothing it wrote ([journald.conf](https://manpages.ubuntu.com/manpages/noble/man5/journald.conf.5.html)).

1. **See what fills it**: `df -h /`, `docker system df` and `journalctl --disk-usage`.
2. **Free room**: `docker image prune --all` removes the images of earlier versions no container uses, and `journalctl --vacuum-size=1G` the oldest lines.
3. **Check the stack**: `docker compose -f compose.server.yaml up -d --wait`.

A disk that fills with the prescription files needs a larger boot volume, inside the 200 GB the quotas allow.
