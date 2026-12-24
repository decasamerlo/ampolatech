# The server

How AmpolaTech's first server is set up and run: a trial that holds demo data alone, which the author reaches through an SSH tunnel ([ADR 0016](../adr/0016-one-virtual-machine-behind-caddy.md)). Each step here is the author's; an agent may help in that session.

**Read this page on `main`, on GitHub**, not in the server's clone: the clone stays at its version, and a fix to this page makes no version.

On the server, every command runs as root from the clone, after `sudo -i` and `cd /opt/ampolatech`. Every `docker compose` command names `-f compose.server.yaml`: a plain one in the clone reads `compose.yaml`, the local demo.

What the server holds:

- **The clone** of this public repository at `/opt/ampolatech`, checked out at the commit whose images run, with that version in `/opt/ampolatech/.env` as `AMPOLATECH_IMAGE_TAG`.
- **The three passwords** in `/etc/ampolatech/secrets/`, each owned by uid 999 at mode 400, never in git, an image or `docker inspect`.
- **The stack** of [`compose.server.yaml`](../../compose.server.yaml), on the images the publish workflow pushed to GHCR.
- **The backup**: a nightly dump uploaded to Oracle Object Storage ([`server/`](../../server/)).
- **The journal**, which keeps every container's lines, at most 4 GB.

## Set up the server

### The account

The Oracle account is on Pay As You Go from day one. In its console:

1. **Make a compartment for the server** in the root compartment. Everything below goes in it unless a step says otherwise, and `<compartment>` stands for its name.
2. **Set its quotas**, in a quota policy in the root compartment. They hold its usage of four resources inside the Always Free limits, as Oracle suggests ([Always Free Resources](https://docs.oracle.com/en-us/iaas/Content/FreeTier/freetier_topic-Always_Free_Resources.htm)): 2 OCPUs and 12 GB of A1, 200 GB of block storage and five volume backups. They hold these and nothing else, so another shape, or Object Storage, can still be billed. The statements follow [Oracle's syntax](https://docs.oracle.com/en-us/iaas/Content/Quotas/Concepts/quota_policy_syntax.htm) [reasoned, unverified]:

   ```text
   set compute-core quota standard-a1-core-count to 2 in compartment <compartment>
   set compute-memory quota standard-a1-memory-count to 12 in compartment <compartment>
   set block-storage quota total-storage-gb to 200 in compartment <compartment>
   set block-storage quota backup-count to 5 in compartment <compartment>
   ```

3. **Set a monthly budget on the compartment**, of 1, the smallest amount Oracle takes, with an alert rule on *Actual Spend* at 1 % of it and your address as the recipient. It emails you when spending starts, up to a day late: Oracle evaluates a budget every 24 hours ([budgets](https://docs.oracle.com/en-us/iaas/Content/Billing/Concepts/budgetsoverview.htm)).

### The instance

1. **Check that the account's home region is São Paulo**: A1 is free in the home region alone.
2. **Create one A1 instance of 2 OCPUs and 12 GB**, from the image `Canonical-Ubuntu-24.04-aarch64`, with the boot volume at Oracle's default of 50 GB. The list also holds a Minimal image, which Oracle says not to use on Arm ([images](https://docs.oracle.com/en-us/iaas/Content/Compute/References/images.htm)). Paste your SSH public key.
3. **An "out of host capacity" answer is retried over several days.** São Paulo has one availability domain, so there is none to fall back to. If Oracle still gives no server, stop here, and create nothing on Amazon, the next provider in ADR 0016, until #245 is revised for it: the backup and the alarms below are Oracle's.
4. **The security list opens SSH alone**, port 22. Ports 80 and 443 open with the public address (#246).
5. **UFW stays off.** Docker bypasses host firewall tools such as UFW ([hosting-oci-free-tier.md](../research/hosting-oci-free-tier.md)).

### The alarms

Make them once the instance has run for a few minutes: the console offers a metric only once it has data. They are free at this size ([Always Free Resources](https://docs.oracle.com/en-us/iaas/Content/FreeTier/freetier_topic-Always_Free_Resources.htm)).

1. **A Notifications topic** with an email subscription to your address, confirmed from the email Oracle sends.
2. **The *Compute Instance Monitoring* plugin**, shown as running among the instance's Oracle Cloud Agent plugins: the memory metric comes from it.
3. **Two alarms, each sending to the topic**, with the instance's OCID in the query [reasoned, unverified]:

   | Alarm | Namespace | Query | Trigger delay |
   | --- | --- | --- | --- |
   | The instance stopped | `oci_compute_infrastructure_health` | `instance_status[1m]{resourceId = "<OCID>"}.groupBy(resourceId).absent(3d)` | 5 minutes |
   | Memory stays high | `oci_computeagent` | `MemoryUtilization[1m]{resourceId = "<OCID>"}.mean() > 90` | 5 minutes |

   The first is an alarm on absence, since a stopped instance has no value for `instance_status` and a threshold on it never fires.
4. **Stop the instance once from the console**, check that the email arrives, and start it again. Do it before the server holds anything: the start may meet "out of host capacity".

How to read their emails:

- **An "OK" email doesn't mean that the server is back.** The absence alarm turns to OK by itself, about three days in, while the instance is still stopped. The console shows the instance's state.
- **A stop nobody asked for may be Oracle reclaiming an idle instance** ([Always Free Resources](https://docs.oracle.com/en-us/iaas/Content/FreeTier/freetier_topic-Always_Free_Resources.htm)). Start it again from the console.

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

The version is the newest one the publish workflow released: its git tag, and both images' tag. It must be newer than `v0.1.0`, which runs PostgreSQL with no init process, so the last command must print `init: true`:

```bash
git clone https://github.com/decasamerlo/ampolatech.git /opt/ampolatech
cd /opt/ampolatech
version='<version>'
git checkout "$version"
echo "AMPOLATECH_IMAGE_TAG=$version" > .env
grep 'init: true' compose.server.yaml
```

Compose reads `.env` from the clone on each command, the backup's included, and git ignores it. The backup's timer needs `tzdata`, installed with Docker above, for its time zone.

### The passwords

The backend's and PostgreSQL's images both run as uid 999, so the files belong to that number, and no other account on the server may hold it. The files' folder is `root`'s at mode 700, which refuses such an account, but one at uid 999 could stop PostgreSQL, and one at gid 999 too could read a password through the running container.

1. **See who holds uid 999**: `getent passwd 999`.
   - **It prints nothing**: go on to step 2.
   - **It prints `ocarun`**, the account Oracle's agent makes with no uid named, so that it takes the highest free one: move it to another uid. The agent is the snap `oracle-cloud-agent`, preinstalled on Oracle's image. The agent is stopped first, since a process that runs on keeps uid 999. That the agent works after the move is [reasoned, unverified], so the last command must show it active:

     ```bash
     getent passwd 899   # prints nothing: 899 is free
     snap stop oracle-cloud-agent
     usermod --uid 899 ocarun
     chown -R ocarun /var/log/oracle-cloud-agent/plugins/runcommand /var/lib/oracle-cloud-agent/plugins/runcommand
     snap start oracle-cloud-agent
     snap services oracle-cloud-agent
     ```

     Then `getent passwd 999` prints nothing.
   - **It prints another account**: stop, and find out what made it before moving it.

   Canonical's own Ubuntu 24.04 image leaves uid 999 free, and gives gid 999 to `systemd-journal`, which the files' mode leaves no access.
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

*Recover from a first start that failed* can be rehearsed only now, before the stack's first start.

```bash
docker compose -f compose.server.yaml up -d --wait
```

It pulls the images, makes the two roles on the first start (`backend/postgres/initdb/`), and exits 0 once all three services are healthy. On this first start, an exit 1 that names PostgreSQL unhealthy means that it failed: see *Recover from a first start that failed*. Then open the tunnel and check that the app answers.

### The backup

The server uploads a dump each night to a bucket it can write to and nothing more. In Oracle's console, in the server's compartment:

1. **A bucket**, `ampolatech-backups`, private.
2. **The policy a lifecycle rule needs**, in the root compartment, before the rule: Oracle takes no rule until its Object Storage service is authorized ([lifecycle policies](https://docs.oracle.com/en-us/iaas/Content/Object/Tasks/usinglifecyclepolicies.htm)).

   ```text
   Allow service objectstorage-sa-saopaulo-1 to manage object-family in compartment <compartment>
   ```

3. **A lifecycle rule on the bucket** that deletes each object 30 days after it was written.
4. **A dynamic group**, `ampolatech-server`, in the account's default identity domain, whose matching rule names the instance alone: `instance.id = '<the instance's OCID>'` ([matching rules](https://docs.oracle.com/en-us/iaas/Content/Identity/dynamicgroups/Writing_Matching_Rules_to_Define_Dynamic_Groups.htm)). A change to the rule can take about an hour to work, and an upload is refused until then.
5. **A policy that lets the group create objects in that bucket and do nothing else**, the shape Oracle gives for write-once access ([common policies](https://docs.oracle.com/en-us/iaas/Content/Identity/policiescommon/commonpolicies.htm)):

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
systemctl start ampolatech-backup.service; journalctl -u ampolatech-backup.service -n 20
```

The namespace is on the tenancy's page in the console. The first run uploads a dump.

**Check that the server can't read, overwrite or delete a dump**, as its instance principal. Name a dump you can lose, such as that first one, since a policy that allows too much would let the second command replace it and the third delete it. *Check the backup* says how to read its name:

```bash
oci() { /opt/oci-cli/bin/oci --auth instance_principal "$@"; }
. /etc/ampolatech/backup.env
b=(--namespace "$AMPOLATECH_BACKUP_NAMESPACE" --bucket-name "$AMPOLATECH_BACKUP_BUCKET" --name '<dump>')
oci os object get "${b[@]}" --file /var/tmp/probe.dump
oci os object put "${b[@]}" --file /etc/hostname --no-multipart --force
oci os object delete "${b[@]}" --force
rm -f /var/tmp/probe.dump
```

Each of the three is refused, and the dump stays in the bucket at its size [reasoned, unverified]: a stand-in for Oracle's storage refused all three.

- **The read's error says "error code 404"**, and names neither an authorization nor an object. It leaves an empty `/var/tmp/probe.dump`, which the last command deletes.
- **The overwrite needs its `--force`.** Without it, the CLI itself asks for a failure when the name exists, so the command fails even where overwriting is allowed.

**Make the alarm on a missed night**, now that the bucket holds a dump: Oracle emits no metric for an empty one ([Object Storage metrics](https://docs.oracle.com/en-us/iaas/Content/Object/Reference/objectstoragemetrics.htm)). It sends to the topic of *The alarms*:

| Alarm | Namespace | Query | Trigger delay |
| --- | --- | --- | --- |
| No dump for a day | `oci_objectstorage` | `PutRequests[1d]{resourceDisplayName = "ampolatech-backups"}.groupBy(resourceDisplayName).absent(3d)` | 60 minutes |

The query, how soon it fires after a missed night, and whether a refused upload counts as a request are [reasoned, unverified]. To test it, run `systemctl stop ampolatech-backup.timer` before a night, wait for the email, then run `systemctl start ampolatech-backup.timer`, which takes the missed dump at once.

[`server/ampolatech-backup.sh`](../../server/ampolatech-backup.sh) uploads from a file, with `--no-multipart`, under a name of its own: under `OBJECT_CREATE` alone, a stand-in for Oracle's storage refused a multipart upload and a name that exists. The lifecycle rule counts a dump's age, not how many there are, so 30 days after the last night that worked the bucket is empty.

## Check the server

After the set-up, and after a change to the server. The commands run on the server unless one says otherwise.

1. **No Oracle API key is on it.** This prints nothing:

   ```bash
   find / -xdev \( -name .oci -o -name 'oci_api_key*' \)
   ```

2. **Port 22 alone answers**, scanned from another machine. The one line with a port is `22/tcp open  ssh`:

   ```bash
   nmap -Pn -p- --open <server>
   ```

3. **An order registers through the tunnel**, open as *Open the tunnel* says, from your own machine. This prints `201`, and <http://localhost:8180> lists the order:

   ```bash
   curl -s -o /dev/null -w '%{http_code}\n' -H 'Content-Type: application/json' \
     -d '{"patientName":"Paciente Inventado","doctorName":"Médica Inventada"}' http://localhost:8180/api/orders
   ```

   Then register one in the app with a prescription file, which *Restore a dump* looks for.
4. **`demo` is the backend's only active profile.** Each line ends in `The following 1 profile is active: "demo"`:

   ```bash
   journalctl CONTAINER_NAME=ampolatech-backend-1 -o cat | grep 'active: "'
   ```

5. **The heap is 768 MB.** Each line reads `Picked up JAVA_TOOL_OPTIONS: -Xmx768m`:

   ```bash
   journalctl CONTAINER_NAME=ampolatech-backend-1 -o cat | grep JAVA_TOOL_OPTIONS
   ```

6. **PostgreSQL has the memory `compose.server.yaml` gives it.** This prints `256MB`:

   ```bash
   docker compose -f compose.server.yaml exec -T postgres psql -U postgres -Atc 'SHOW shared_buffers'
   ```

7. **Three requests of 40 MB at once register.** This prints `201` three times. The files stay in the database, and add about 140 MB to each dump, until *Wipe the demo data*:

   ```bash
   f=/var/tmp/probe.pdf
   { printf '%%PDF-1.4\n'; head -c 10485751 /dev/urandom; } > "$f"
   for request in 1 2 3; do
     curl -s -o /dev/null -w '%{http_code}\n' -F "files=@$f" -F "files=@$f" -F "files=@$f" -F "files=@$f" \
       http://127.0.0.1:8080/api/prescriptions &
   done; wait; rm "$f"
   ```

8. **No password is in git, in an image or in `docker inspect`'s output.** This searches them, and the containers' own files, for the three passwords, and prints `0`:

   ```bash
   s=/etc/ampolatech/secrets
   {
     git log --all --patch; cat .env
     docker image inspect $(docker image ls -q); docker inspect $(docker ps -aq)
     for c in $(docker ps -aq); do docker export "$c"; done
   } | grep -acF -f "$s/postgres-password" -f "$s/ampolatech-owner-password" -f "$s/ampolatech-app-password"
   ```

9. **The containers' lines are in the journal alone.** The first command prints a count above 0 for each service, and the second, which counts the lines syslog has from a container, prints `0`:

   ```bash
   for s in postgres backend web; do journalctl CONTAINER_NAME=ampolatech-$s-1 -o cat | wc -l; done
   grep -cE ' [0-9a-f]{12}\[[0-9]+\]: ' /var/log/syslog
   ```

10. **The journal is limited to 4 GB, with no limit by days.** The last `ForwardToSyslog` is `no`, `SystemMaxUse=4G` is there, and no line names `MaxRetentionSec`:

    ```bash
    systemd-analyze cat-config systemd/journald.conf | grep -E '^(ForwardToSyslog|SystemMaxUse|MaxRetentionSec)='
    ```

11. **The app comes back after a restart, with no command run.** Run `reboot`, wait a few minutes, and open the tunnel again. From your own machine, this prints `200`:

    ```bash
    curl -s -o /dev/null -w '%{http_code}\n' http://localhost:8180/api/orders
    ```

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
- **The `ALTER ROLE` alone fails nothing at once.** For `ampolatech_app`, the app answers on its open connections and fails once they close. For `ampolatech_owner`, it keeps answering, and only the backend's next start fails.
- **Only the restart makes the backend read the new file**: `up -d` doesn't recreate it for a changed file.
- **The superuser's file is read only on the first start on an empty volume.** A changed file and a restarted PostgreSQL change nothing; its password changes through `ALTER ROLE postgres` and the file together.

## Check the backup

**Take a dump by hand**: `systemctl start ampolatech-backup.service`, then `journalctl -u ampolatech-backup.service -n 20`.

**Read the latest dump's date** with your own login, from your machine, since the server can't list the bucket: the console's bucket page, or `oci os object list --namespace <namespace> --bucket-name ampolatech-backups --all --query 'data[-1].name'` [reasoned, unverified], since each name carries its time in UTC and the list comes sorted by name.

## Restore a dump

1. **Download the dump with your own login**, from the console or with `oci os object get`, and copy it to the server with `scp`.
2. **Read the whole dump before anything is deleted**, with the stack running, on a new server too, set up as above to the stack's start. The first command prints the dump's contents, and both exit 0:

   ```bash
   docker compose -f compose.server.yaml exec -T postgres pg_restore --list < '<dump>'
   docker compose -f compose.server.yaml exec -T postgres pg_restore --file=/dev/null < '<dump>'
   ```

   The second reads the data too: a dump cut short in the copy passes the first and fails the second.
3. **Start from an empty volume, with three newly generated passwords**: `docker compose -f compose.server.yaml down -v`, then step 3 of *The passwords* again.
4. **Start PostgreSQL alone**, so `create-roles.sh` makes the roles: `docker compose -f compose.server.yaml up -d --wait postgres`.
5. **Restore**: `docker compose -f compose.server.yaml exec -T postgres pg_restore -U postgres -d ampolatech --exit-on-error < '<dump>'`, which exits 0.
6. **Start the rest**: `docker compose -f compose.server.yaml up -d --wait`. Liquibase's update summary in the backend's log reads `Run: 0`, and an order registered before the dump is listed, its prescription file reading back.
7. **On a new server, put its OCID in the dynamic group's rule**, which names the old one, and set up the rest of *The backup*: until then its uploads are refused.

The traps:

- **With the whole stack started first**, the same command without `--exit-on-error` gives 38 errors and a mixed database, on which the backend starts with no error. To put it right, stop the backend and run `pg_restore --clean --if-exists --exit-on-error`.
- **With no roles**, `pg_restore` exits 1, on `role "ampolatech_owner" does not exist`.
- **A dump made before an applied changeset was edited** restores with exit 0, and the edited version then refuses to start.
- **`--no-owner --role=ampolatech_owner`**, which ADR 0016 gives for a move to a managed PostgreSQL, isn't needed here.

## Recover from a first start that failed

**This case is only for a volume on which the stack has never started**: its fix, `down -v`, deletes the volume. On any other volume the same sign has another cause, so check `df -h /` first: a full disk leaves PostgreSQL unhealthy too, and its fix is *Recover from a full disk*.

The signs:

- `up -d --wait` exits 1, naming PostgreSQL unhealthy: its healthcheck requires both roles, and a first start that failed inside the init restarts with "Skipping initialization" and none;
- the backend restarts on `password authentication failed` while PostgreSQL is healthy.

Check the roles: `docker compose -f compose.server.yaml exec -T postgres psql -U postgres -Atc "SELECT rolname FROM pg_roles WHERE rolname LIKE 'ampolatech%'"`. PostgreSQL's log names the cause, such as a password file that is empty or not owned by 999: `journalctl CONTAINER_NAME=ampolatech-postgres-1`.

Fix the cause, then remove the volume, which holds no data yet, and start again:

```bash
docker compose -f compose.server.yaml down -v
docker compose -f compose.server.yaml up -d --wait
```

Fixing a role's file and running `up -d` again leaves the roles missing: the init runs only on an empty volume.

**To rehearse the case**, before the stack's first start, empty one role's file and start the stack, which exits 1 and names PostgreSQL unhealthy:

```bash
: > /etc/ampolatech/secrets/ampolatech-app-password
docker compose -f compose.server.yaml up -d --wait
```

Then recover as above. The cause is fixed by step 3 of *The passwords*, which makes the files again.

## Wipe the demo data

```bash
docker compose -f compose.server.yaml down -v
docker compose -f compose.server.yaml up -d --wait
```

The same password files make the roles again, and the demo pharmacy is seeded again. The dumps in the bucket are untouched.

## Put a new version on the server, or go back

Each version is a git tag, and both images carry it. To move to another one, newer or older, but newer than `v0.1.0` (*The clone and its version*):

```bash
version='<version>'
git fetch --tags
git checkout "$version"
echo "AMPOLATECH_IMAGE_TAG=$version" > .env
install -m 644 server/ampolatech-backup.service server/ampolatech-backup.timer /etc/systemd/system/
install -m 644 server/journald.conf /etc/systemd/journald.conf.d/zz-ampolatech.conf
systemctl daemon-reload && systemctl restart systemd-journald
docker compose -f compose.server.yaml pull
docker compose -f compose.server.yaml up -d --wait
```

The clone moves with the images, since the stack mounts `backend/postgres/initdb` from it. The files of `server/` are installed again, since the set-up copied them to `/etc`. The backend runs Liquibase as it starts. An older version starts on a database with one changeset more when that changeset only adds, such as a nullable column; one that drops or renames what the older version reads leaves it failing [reasoned, unverified], and a restore of a dump made before the change goes back instead.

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
