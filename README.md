# Template Spring Boot + React

Point de départ pour une application complète : API **Spring Boot 4** (Java 25), site **React** (Vite),
back-office **Refine**, application mobile **Expo**. Le tout dans un monorepo Bun, typé de bout en bout
par le contrat OpenAPI de l'API.

| Dossier | Contenu |
|---|---|
| `apps/api` | Spring Boot 4.2, PostgreSQL, Flyway, JPA, Spring Security (tokens opaques glissants), JobRunr, JTE, S3 |
| `apps/web` | Vite, React 19, TanStack Router + Query, Tailwind 4, shadcn/Radix, react-hook-form, i18next |
| `apps/admin` | Refine 5 headless, mêmes composants que le web |
| `apps/mobile` | Expo SDK 58, Expo Router, NativeWind, zustand + SecureStore |
| `packages/api-client` | Client généré par orval (hooks React Query, types, schémas zod) + traductions des codes d'erreur |
| `packages/auth-client` | Intercepteur axios de refresh (mobile, web, admin) et session navigateur |
| `packages/ui` | Composants shadcn partagés par le web et l'admin |

Déjà en place : inscription, connexion, sessions par appareil, refresh avec rotation et détection de
réutilisation, mot de passe oublié, vérification d'email, double authentification (TOTP + codes de
récupération), rôles et permissions, médiathèque S3 (upload direct par URL signée), emails, jobs,
push Expo, rate limiting, cache, journal d'audit, et un domaine d'exemple (`example/`, des notes avec
une image de couverture) branché sur les trois fronts.

## Prérequis

- **JDK 25** : `sdk env install` dans `apps/api` (fichier `.sdkmanrc`), ou tout JDK 25.
- **Bun** 1.4 ou plus.
- **Docker** (ou Podman) : services de dev et tests d'intégration (Testcontainers).

## Démarrage

```sh
bun install
bun run dev:services   # Postgres 16, Garage (S3) et Mailpit
bun run dev:api        # http://localhost:8080 (Swagger : /swagger-ui.html)
bun run dev:web        # http://localhost:5173
bun run dev:admin      # http://localhost:5174
```

Premier administrateur :

```sh
bun run admin:create vous@example.com "Votre nom"   # mot de passe en 3e argument (optionnel)
```

Fonctionne pendant que l'API tourne. Sans mot de passe, celui qui est généré s'affiche dans la
console. Avec un compte existant, la commande lui ajoute simplement le rôle `ADMIN`.

Mobile : `bun run dev:mobile`, puis un *development build* (`expo run:android` / `expo run:ios`).
Sur l'émulateur Android, l'API est sur `http://10.0.2.2:8080` (déjà le défaut en dev) et les images S3
demandent `S3_PUBLIC_ENDPOINT=http://10.0.2.2:3900` au lancement de l'API.

Outils de dev :

| URL | |
|---|---|
| http://localhost:8025 | Mailpit : les emails envoyés en dev |
| http://localhost:8000/dashboard | Tableau de bord JobRunr |
| http://localhost:8080/swagger-ui.html | Swagger UI |
| http://localhost:3900 | Garage (S3), bucket `app` |

En dev, le web et l'admin partagent le cookie de refresh (même hôte `localhost`, les ports ne
comptent pas pour les cookies) : se connecter dans l'un remplace la session de l'autre. En production,
chacun a son domaine.

## Scripts

| Script | Rôle |
|---|---|
| `dev:services` / `dev:services:down` | Services de dev (Docker Compose) |
| `dev:api`, `dev:web`, `dev:admin`, `dev:mobile` | Serveurs de dev |
| `api:generate` | Exporte `openapi.json` puis régénère `packages/api-client` |
| `lint` / `format` | Biome sur tous les fronts |
| `typecheck` / `test` | Tous les workspaces |
| `build` | Build du web et de l'admin |
| `check` | Tout : Spotless + `mvnw verify`, lint, typecheck, tests front. **À lancer avant de pousser** : la CI ne teste pas. |

## Architecture en bref

**Contrat d'API.** Les contrôleurs Spring sont la source de vérité. Un test (`OpenApiExportTest`) écrit
`apps/api/openapi.json`, orval en génère le client (`packages/api-client/src/generated`). Les deux
sont commités : un changement d'API apparaît dans la revue, et renommer un champ Java casse le
typecheck des fronts aux endroits concernés. `OperationIdTest` impose un `operationId` et un `@Tag` à
chaque endpoint (ce sont les noms des hooks générés : `listNotes` → `useListNotes`).

**Erreurs.** Toutes les erreurs sont des `ProblemDetail` (RFC 9457) avec un `code` stable
(`auth.invalid_credentials`, `note.not_found`…) et, pour la validation, `errors: { champ: [codes] }`
(`not_blank`, `size`, `email`, `taken`…). Les fronts traduisent ces codes
(`packages/api-client/src/locales/*.json`) ; un test vérifie que chaque code déclaré dans l'API est
traduit. Côté client, les schémas zod générés renvoient les mêmes codes
(`installApiValidationCodes()`), donc un formulaire affiche pareil une erreur locale et une erreur
serveur.

**Authentification.** Tokens opaques (`at_…` / `rt_…`, seul leur hash est stocké). Access token de
60 min, refresh token de 30 jours glissants, avec rotation à chaque refresh et une fenêtre de grâce
pour les requêtes concurrentes (plusieurs onglets). Rejouer un refresh token déjà utilisé révoque
toute la session. Le mobile garde le refresh token dans SecureStore et l'envoie dans le corps ; le
navigateur le reçoit en cookie `httpOnly`, `Secure`, `SameSite=Strict`, limité à `/api/v1/auth`
(en-tête `X-Client: web`) et garde l'access token en mémoire uniquement. Le web et l'admin sont donc
servis **depuis la même origine que l'API** : proxy Vite en dev, Caddy en production.

**Jobs.** Emails, push et nettoyages passent par JobRunr (stockage Postgres, relancés en cas
d'échec), toujours mis en file **après** le commit. Les tâches planifiées utilisent `@Scheduled` +
ShedLock (une seule instance les exécute).

## Ajouter un domaine

Exemple : des « projets ». Partez de `apps/api/src/main/java/dev/template/api/example/`, qui contient
un domaine complet (notes) : copiez-le, renommez, puis adaptez.

1. **Migration** : `src/main/resources/db/migration/V5__projects.sql`. Clé primaire `uuid` (générée
   par l'application, UUID v7), `created_at` / `updated_at` en `timestamptz`, clés étrangères avec
   `on delete cascade` si les lignes appartiennent à un utilisateur. Une fois en production, une
   migration ne se modifie plus : on en ajoute une nouvelle.
2. **Entité** `Project extends BaseEntity` (id UUID v7 et horodatage fournis). Le schéma est validé
   au démarrage (`ddl-auto: validate`) : une différence avec la migration fait échouer le démarrage.
3. **Repository** `ProjectRepository extends JpaRepository<Project, UUID>`. Ajoutez
   `JpaSpecificationExecutor` pour la recherche, et `@JaversSpringDataAuditable` pour tracer les
   modifications dans le journal d'audit.
4. **DTO** dans `ProjectDtos` : un `record` d'entrée (`@Schema(name = "ProjectInput")`, contraintes
   Jakarta Validation) et un `record` de sortie (`@Schema(name = "Project")`, champs toujours présents
   marqués `requiredMode = REQUIRED` pour qu'ils ne soient pas optionnels en TypeScript). Pas
   d'enveloppe : on renvoie l'objet, ou `PageResponse<T>` pour une liste.
5. **Mapper** MapStruct `ProjectMapper` (interface, `@Mapper`). Un champ de sortie non mappé est une
   erreur de compilation.
6. **Autorisation** : un bean `@Component("projectAccess")` avec `canView` / `canEdit`, utilisé dans
   `@PreAuthorize("@projectAccess.canEdit(#id, principal)")`. Pour une permission globale, ajoutez-la
   à l'enum `Permission` et au rôle concerné dans `Role`.
7. **Service** `ProjectService` (`@Transactional`) : la logique, et les erreurs métier via
   `ApiException.notFound("project.not_found")`, `ApiException.conflict(…)`… Déclarez chaque code
   comme constante `static final String` : le test de traduction les retrouve ainsi.
8. **Contrôleur** `ProjectController` : `@RequestMapping("/api/v1/projects")`, `@Tag(name = "projects")`
   et un `@Operation(operationId = "…")` sur chaque méthode. Un contrôleur admin séparé
   (`/api/v1/admin/projects`, `@PreAuthorize("hasAuthority('…')")`) si besoin.
9. **Suppression d'un utilisateur** : si les projets lui appartiennent et ont des fichiers, écoutez
   `UserEvents.Deleting` comme `NoteService.onUserDeleting`.
10. **Tests** : une classe `ProjectTest extends IntegrationTest` (vraie base Postgres, vrai S3 Garage,
    helpers `register`, `postJson`, `bearer`…), sur le modèle de `NoteTest`.
11. **Traductions** des nouveaux codes d'erreur dans `packages/api-client/src/locales/fr.json` et
    `en.json`.
12. **Client** : `bun run api:generate`. Les hooks `useListProjects`, `useCreateProject`… et les
    schémas zod `CreateProjectBody`… sont disponibles dans `@app/api-client` et `@app/api-client/zod`.
13. **Fronts** : pages web dans `apps/web/src/routes/_app/projects/` (voir `notes/`), écrans mobiles
    dans `apps/mobile/app/(app)/projects/`, ressource admin dans
    `apps/admin/src/providers/data-provider.ts` (entrée `resources`) et `App.tsx`.
14. `bun run check`.

## Ajouter une collection de médias

Les fichiers sont rattachés à un « propriétaire » (une entité) et rangés en collections, comme
spatie/laravel-medialibrary. L'upload ne passe pas par l'API : le client demande une URL signée,
envoie le fichier directement au stockage S3, puis confirme ; l'API vérifie alors le type et la
taille réels.

1. L'entité implémente `HasMedia` (`mediaOwnerType()` et `getId()`), avec une constante
   `MEDIA_OWNER_TYPE = "project"`.
2. Un enum `ProjectMedia implements MediaCollection` décrit les collections et leurs règles :

   ```java
   public enum ProjectMedia implements MediaCollection {
       LOGO(MediaRules.create().singleFile().accepts("image/png", "image/webp").maxSize(DataSize.ofMegabytes(2))),
       ATTACHMENTS(MediaRules.create().accepts("application/pdf").maxSize(DataSize.ofMegabytes(20)));
       // …
   }
   ```

   Le nom de la constante (en minuscules) est stocké en base : ne le renommez jamais.
   `singleFile()` remplace le fichier précédent à chaque nouvel upload.
3. Un `@Component` qui implémente `MediaOwnerResolver` : type de propriétaire, collections, et
   `resolveEditable` qui charge l'entité et vérifie que l'utilisateur peut la modifier (voir
   `NoteMediaOwner`). Les endpoints génériques `/api/v1/media/…` l'utilisent automatiquement.
4. Dans le service : `media.first(project, ProjectMedia.LOGO)`, `media.all(…)`,
   `media.firstForOwners(…)` pour une liste sans requête N+1, `media.clear(…)`, et
   `media.deleteAllFor(project)` à la suppression. Les fichiers S3 sont supprimés après le commit.
5. Côté client, une seule fonction pour tous les fronts :

   ```ts
   import { uploadMedia } from "@app/api-client"
   await uploadMedia({ ownerType: "project", ownerId: id, collection: "logo" }, file)
   ```

Les uploads jamais confirmés sont purgés par un job planifié (`app.media.pending-ttl`).

## Régénérer le client d'API

```sh
bun run api:generate
```

La commande lance `OpenApiExportTest` (il démarre l'application avec Testcontainers : Docker doit
tourner), écrit `apps/api/openapi.json`, puis lance orval dans `packages/api-client`. Commitez les
deux. Ne modifiez jamais `src/generated/` à la main : le code y est écrasé à chaque génération.
Ce qui est écrit à la main dans le client (`http.ts`, `problem.ts`, `upload.ts`, `zod-codes.ts`,
`locales/`) n'est pas touché.

## Stockage

En dev, Garage (compatible S3) tourne dans Docker ; `docker/garage/init.sh` crée le bucket, la clé et
la règle CORS. En production, n'importe quel S3 (Scaleway, OVH, Cloudflare R2, AWS…) : variables
`S3_*` dans `api.env`. **Le bucket doit avoir une règle CORS**, sinon les navigateurs ne peuvent pas
y envoyer de fichiers :

```xml
<CORSConfiguration>
  <CORSRule>
    <AllowedOrigin>https://example.com</AllowedOrigin>
    <AllowedOrigin>https://admin.example.com</AllowedOrigin>
    <AllowedMethod>GET</AllowedMethod>
    <AllowedMethod>HEAD</AllowedMethod>
    <AllowedMethod>PUT</AllowedMethod>
    <AllowedHeader>*</AllowedHeader>
    <ExposeHeader>ETag</ExposeHeader>
  </CORSRule>
</CORSConfiguration>
```

Le bucket reste privé : les fichiers sont servis par des URLs signées temporaires.

## Déploiement

Un push sur `main` lance `.github/workflows/deploy.yml` : construction des images `api`, `web` et
`admin`, publication sur GHCR, puis déploiement sur le VPS par SSH (`docker/prod/deploy.sh`, qui
attend que l'API soit saine). La CI ne lance pas les tests : `bun run check` en local avant de pousser.

Sur le VPS (Docker et Compose installés, ports 80 et 443 ouverts, DNS des deux domaines pointant
dessus) :

```sh
mkdir -p /srv/app && cd /srv/app
# .env : domaines, email Let's Encrypt, mot de passe Postgres (modèle : docker/prod/.env.example)
# api.env : S3, SMTP, clé de chiffrement…            (modèle : apps/api/.env.example)
```

Secrets et variables GitHub (environnement `production`) : `VPS_HOST`, `VPS_USER`, `VPS_SSH_KEY`,
`VPS_KNOWN_HOSTS` (`ssh-keyscan <hôte>`), et la variable `DEPLOY_PATH` si ce n'est pas `/srv/app`.
L'utilisateur SSH doit pouvoir lancer `docker`.

Caddy obtient les certificats HTTPS, sert le web et l'admin, et route `/api` vers l'API sur chacun
des deux domaines. Flyway applique les migrations au démarrage de l'API.

```sh
./deploy.sh <sha>   # revenir à une version précédente
./deploy.sh         # relancer la version en place
docker compose -f docker-compose.prod.yml run --rm api --create-admin=vous@example.com --name=Vous
```

Application mobile : EAS Build (`eas.json`), avec `EXPO_PUBLIC_API_URL=https://example.com`.
