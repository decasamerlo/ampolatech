#!/usr/bin/env bash
# Dumps AmpolaTech's database and uploads the dump to the bucket in Oracle
# Object Storage that ampolatech-backup.timer names, under a name of its own.
# docs/runbooks/server.md says how it is installed and how a dump is
# restored.
#
# It uploads as the server's instance principal, which a policy allows
# OBJECT_CREATE alone on that bucket: the server holds no key, and can't
# read, overwrite or delete a dump. Under OBJECT_CREATE alone Oracle refuses
# a multipart upload, which the CLI sends from a pipe at any size, and from
# a file over 128 MiB unless --no-multipart is given; so the dump goes to a
# file first.
set -euo pipefail

: "${AMPOLATECH_BACKUP_NAMESPACE:?the Object Storage namespace}"
: "${AMPOLATECH_BACKUP_BUCKET:?the bucket the dumps go to}"
clone=/opt/ampolatech

dump=$(mktemp --tmpdir=/var/tmp ampolatech-XXXXXX.dump)
trap 'rm -f "$dump"' EXIT

docker compose --project-directory "$clone" --file "$clone/compose.server.yaml" \
  exec -T postgres pg_dump --username=postgres --format=custom ampolatech >"$dump"

/opt/oci-cli/bin/oci os object put \
  --auth instance_principal \
  --namespace "$AMPOLATECH_BACKUP_NAMESPACE" \
  --bucket-name "$AMPOLATECH_BACKUP_BUCKET" \
  --name "ampolatech-$(date -u +%Y-%m-%dT%H%M%SZ).dump" \
  --file "$dump" \
  --no-multipart
