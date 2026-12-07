# Conventions du template

Monorepo Bun : `apps/api` (Spring Boot 4.2, Java 25), `apps/web` (Vite + TanStack Router),
`apps/admin` (Refine 5 headless), `apps/mobile` (Expo SDK 58), `packages/api-client` (orval),
`packages/auth-client` (refresh, session navigateur), `packages/ui` (shadcn partagé web/admin).
Le README explique le démarrage, l'ajout d'un domaine et le déploiement.

## Vérifier

- `bun run check` avant de considérer un travail fini : Spotless + `mvnw verify`, Biome, typecheck
  et tests de tous les workspaces. La CI ne teste pas.
- Tests API : `cd apps/api && ./mvnw verify` (Testcontainers : Docker ou Podman doit tourner).
  `./mvnw spotless:apply` pour formater le Java.
- Après tout changement de contrôleur ou de DTO : `bun run api:generate`, puis typecheck des fronts.

## API

- **Rangement par domaine** (`auth/`, `user/`, `example/`…) : entité, repository, DTO, mapper,
  service, contrôleurs et règles d'accès ensemble. `common/` ne contient que le transversal.
- **Pas d'enveloppe** : un objet, ou `PageResponse<T>` (`{ items, page }`) pour une liste.
- **Erreurs = ProblemDetail + `code` stable**, levées par `ApiException` (`notFound`, `conflict`,
  `field`…). Chaque code est une constante `static final String` du domaine (`"note.not_found"`) et
  doit être traduit dans `packages/api-client/src/locales/{fr,en}.json` (un test le vérifie). Les
  erreurs de validation sont des codes (`not_blank`, `size`, `taken`), jamais des phrases.
- **`operationId` et `@Tag` obligatoires** sur chaque endpoint (`OperationIdTest`) : ce sont les noms
  des fonctions et hooks générés.
- DTO en `record`, `@Schema(name = …)` explicite, `requiredMode = REQUIRED` pour les champs toujours
  présents. Mapping MapStruct (un champ cible non mappé ne compile pas).
- Autorisation : `@PreAuthorize` + beans `@xxxAccess` (l'équivalent des Policies). Une id inconnue
  passe la règle d'accès pour que le service réponde 404.
- **PostgreSQL partout**, tests compris (jamais H2). Migrations **Flyway uniquement**,
  `ddl-auto: validate`. Une migration déjà en production ne se modifie plus : on en ajoute une,
  additive (colonne nullable ou avec défaut, puis nettoyage dans une version suivante).
- Effets de bord (emails, push, suppression S3) **après le commit** : `JobDispatcher`,
  `@TransactionalEventListener(AFTER_COMMIT)`. Pas d'appel HTTP dans une transaction.
- Durées en YAML (`Duration`), configuration typée (`@ConfigurationProperties` dans `common/config`).
- Jackson 3 : imports `tools.jackson.*` (pas `com.fasterxml.jackson.databind`).
- Tests d'intégration : `extends IntegrationTest` (vraie base, vrai S3 Garage, GreenMail, jobs
  synchrones), helpers `register`, `login`, `postJson`, `bearer`.

## Contrat et code généré

- `apps/api/openapi.json` et `packages/api-client/src/generated/` sont **commités** et ne se modifient
  **jamais à la main** : on change le Java, puis `bun run api:generate`.
- Les fronts passent toujours par `@app/api-client` (hooks React Query, `uploadMedia`, `errorMessage`)
  et `@app/api-client/zod` pour les formulaires. Pas d'appel `axios`/`fetch` direct vers l'API.

## Fronts

- Textes en fr et en (mêmes clés, testé). Erreurs affichées via `errorMessage` / `fieldMessage`.
- Web et admin : composants dans `packages/ui` (le web garde ses composants propres à l'app),
  servis depuis l'origine de l'API (proxy Vite, Caddy en prod) pour le cookie de refresh.
- Mobile : structure Expo Router (`app/(auth)`, `app/(app)`, `Stack.Protected`), NativeWind,
  état d'auth dans `store/auth-store.ts` (SecureStore).
- Lint et format : Biome (`bun run format`).

## Environnement local

- Java 25 via sdkman (`apps/api/.sdkmanrc`), qui n'est pas forcément le JDK par défaut :
  `JAVA_HOME=~/.sdkman/candidates/java/25.0.5.1+2-tem`.
- Avec Podman au lieu de Docker : `systemctl --user start podman.socket`, puis
  `DOCKER_HOST=unix:///run/user/$UID/podman/podman.sock`,
  `TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE` (même socket) et `TESTCONTAINERS_RYUK_DISABLED=true`.

## Git

Commits courts, en français, sans trailer de co-auteur.
