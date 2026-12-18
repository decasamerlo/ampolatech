# shellcheck shell=bash
# Reads the two passwords create-roles.sh gives AmpolaTech's roles, each from
# its variable or from the file its _FILE variable names, as the official
# postgres image reads POSTGRES_PASSWORD. compose.yaml sets the variables; a
# stack that keeps its passwords in files sets the _FILE variables instead.
#
# The image runs this folder's files in one sorted list, so this file's name
# sorts before create-roles.sh. It sources a file that isn't executable, and
# file_env exists only inside its entrypoint, so this file's mode is 644: run
# as a script of its own, it would fail on "file_env: command not found".
#
# file_env exports an empty value when neither the variable nor its _FILE is
# set, and create-roles.sh would then make both roles with no password. The
# two checks below stop the first start instead, before any role exists.

file_env AMPOLATECH_OWNER_PASSWORD
file_env AMPOLATECH_APP_PASSWORD
: "${AMPOLATECH_OWNER_PASSWORD:?is empty: set it or AMPOLATECH_OWNER_PASSWORD_FILE}"
: "${AMPOLATECH_APP_PASSWORD:?is empty: set it or AMPOLATECH_APP_PASSWORD_FILE}"
