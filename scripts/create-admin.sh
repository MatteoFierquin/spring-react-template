#!/bin/sh
# Creates an admin (or gives the ADMIN role to an existing user) against the dev database.
# Starts the app on a random port, without job server: works while `bun run dev:api` is running.
#
#   bun run admin:create you@example.com ["Your Name"] [password]
set -eu

if [ $# -lt 1 ]; then
  echo "Usage: bun run admin:create <email> [name] [password]" >&2
  exit 1
fi

args="--create-admin=$1"
[ $# -ge 2 ] && args="$args --name=$2"
[ $# -ge 3 ] && args="$args --password=$3"

cd "$(dirname "$0")/../apps/api"
exec ./mvnw -q spring-boot:run -Dspring-boot.run.profiles=dev \
  -Dspring-boot.run.arguments="--server.port=0 --jobrunr.dashboard.enabled=false --jobrunr.background-job-server.enabled=false $args"
