#!/usr/bin/env bash
# Checks that each commit it is given leaves alone every changeset main
# holds: Liquibase refuses to start on a database where a changeset that
# already ran has changed, a comment included, and runs a moved one
# again (backend/README.md).
#
#   scripts/check-changesets.sh <commit>...
#
# A changeset file is a .sql file under the backend's db/ resources, and
# main is origin/main. Each commit is compared with its first parent. A
# commit whose message holds a line `Rewrites-Changesets: <reason>`
# passes, for a rewrite made on purpose (docs/conventions/git.md).
#
# Prints each changeset file a commit edits or deletes, a move counting
# as a deletion, with the commit, then how to go on, and exits 1 when
# there is one. It prints nothing and exits 0 when there is none, and
# exits 2 when it is given nothing to check or something that isn't a
# commit, or there is no origin/main to compare with.
set -euo pipefail

CHANGESETS_RE='^backend/app/src/main/resources/db/.*\.sql$'
REWRITES_RE='^Rewrites-Changesets: [^[:space:]]'
MAIN=refs/remotes/origin/main

if [ "$#" -eq 0 ]; then
  echo "check-changesets: name the commits to check, such as HEAD" >&2
  exit 2
fi
for commit in "$@"; do
  if ! git rev-parse --verify --quiet "$commit^{commit}" >/dev/null 2>&1; then
    echo "check-changesets: $commit isn't a commit in this repository" >&2
    exit 2
  fi
done
if ! git rev-parse --verify --quiet "$MAIN^{commit}" >/dev/null; then
  echo "check-changesets: there is no origin/main to read main's changesets from; run git fetch origin main" >&2
  exit 2
fi

status=0
for commit in "$@"; do
  id=$(git rev-parse --short "$commit")
  if git log -1 --format=%B "$commit" | grep -Eq "$REWRITES_RE"; then
    continue
  fi
  # --no-renames reports a move as the deletion of its old path, which is
  # the path main holds. -z prints each path as it is, where git would
  # quote one holding a character git calls unusual.
  if git rev-parse --verify --quiet "$commit^1" >/dev/null; then
    changes=$(git diff-tree -r -z --no-renames --no-commit-id --name-status "$commit^1" "$commit" | tr '\0' '\n')
  else
    changes=$(git diff-tree -r -z --no-renames --no-commit-id --name-status --root "$commit" | tr '\0' '\n')
  fi
  while IFS= read -r change && IFS= read -r path; do
    case $change in
      M) verb=edits ;;
      D) verb=deletes ;;
      *) continue ;;
    esac
    if [[ $path =~ $CHANGESETS_RE ]] && git cat-file -e "$MAIN:$path" 2>/dev/null; then
      echo "$id: $verb $path, a changeset main holds" >&2
      status=1
    fi
  done <<<"$changes"
done

if [ "$status" -eq 1 ]; then
  echo "check-changesets: a changeset that ran is never edited, moved or deleted, its comments included: change the schema with a new changeset instead. A rewrite made on purpose takes a paragraph of its own above the trailers, Rewrites-Changesets: <reason>, and a database that ran the old changesets is then recreated (docs/conventions/git.md)" >&2
fi
exit "$status"
