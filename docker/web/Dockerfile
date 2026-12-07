# syntax=docker/dockerfile:1
# Static image for apps/web or apps/admin. Build context: the repository root.
#   docker build -f docker/web/Dockerfile --build-arg APP=web .
#   docker build -f docker/web/Dockerfile --build-arg APP=admin .
ARG APP=web

FROM docker.io/oven/bun:1.4 AS build
ARG APP
WORKDIR /repo
# Manifests first: the install layer is cached until a package.json or the lockfile changes.
COPY package.json bun.lock bunfig.toml ./
COPY apps/web/package.json apps/web/
COPY apps/admin/package.json apps/admin/
COPY apps/mobile/package.json apps/mobile/
COPY packages/api-client/package.json packages/api-client/
COPY packages/auth-client/package.json packages/auth-client/
COPY packages/ui/package.json packages/ui/
# Only this app and the workspaces it uses (not Expo / React Native).
RUN bun install --frozen-lockfile --filter "@app/${APP}"
COPY packages packages
COPY apps/${APP} apps/${APP}
RUN bun run --cwd apps/${APP} build

FROM docker.io/library/caddy:2-alpine
ARG APP
COPY docker/web/Caddyfile /etc/caddy/Caddyfile
COPY --from=build /repo/apps/${APP}/dist /srv
EXPOSE 80
