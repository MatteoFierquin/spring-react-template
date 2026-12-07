#!/bin/sh
# Deploys a version on the VPS, from the folder holding docker-compose.prod.yml, .env and api.env.
# Run by .github/workflows/deploy.yml, usable by hand too:
#
#   ./deploy.sh <sha>   deploy (or roll back to) the images of this commit
#   ./deploy.sh         restart the currently deployed version
#
# The deployed version is written to .image-tag.
set -eu

cd "$(dirname "$0")"

if [ $# -ge 1 ]; then
  tag="$1"
elif [ -f .image-tag ]; then
  tag="$(cat .image-tag)"
else
  echo "No known version: ./deploy.sh <sha>" >&2
  exit 1
fi

export IMAGE_TAG="$tag"
compose="docker compose -f docker-compose.prod.yml"

# Only the CI is logged in to the registry: run by hand, fall back to the images already here.
if ! $compose pull --quiet api web admin 2> /dev/null; then
  echo "Registry unreachable: using local images." >&2
fi
$compose up -d --no-build --remove-orphans

# Wait for the API healthcheck (Flyway migrations run at startup).
container="$($compose ps -q api)"
i=0
until [ "$(docker inspect -f '{{.State.Health.Status}}' "$container")" = healthy ]; do
  i=$((i + 1))
  if [ "$i" -gt 60 ]; then
    echo "API not healthy after 3 minutes." >&2
    $compose ps
    $compose logs --tail=80 api
    exit 1
  fi
  sleep 3
done

echo "$tag" > .image-tag
echo "Version $tag deployed."

# Unused images older than a week (recent ones stay available for a rollback).
docker image prune -af --filter "until=168h" > /dev/null
