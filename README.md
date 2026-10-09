# Koba-Pay

Super-App Mobile Money : API REST de paiement développée avec Spring Boot, PostgreSQL et front Angular.

> **État actuel : Sprint 2 terminé (Semaine 2) : Services métier, API REST sécurisée, Swagger.**
> Le backend est complet : gestion des utilisateurs, portefeuilles et transactions, authentification JWT avec refresh token, documentation OpenAPI et tests. Le front Angular connecté à l'API arrive au Sprint 3.

## Avancement

| Sprint | Contenu                                                                                                               | Statut  |
| ------ | --------------------------------------------------------------------------------------------------------------------- | ------- |
| S1     | `docker-compose` PostgreSQL, entités JPA, repositories, init Angular + TailwindCSS                                    | Terminé |
| S2     | Services métier (création, dépôt, retrait), controllers REST, DTOs, `@Valid`, Swagger UI, authentification JWT, tests | Terminé |
| S3     | Écrans Angular connectés à l'API, gestion visuelle des erreurs, démo                                                  | À venir |

### Périmètre S1

- [x] `docker-compose.yml` : PostgreSQL + Adminer
- [x] Backend Spring Boot initialisé et connecté à PostgreSQL
- [x] Entités : `UserEntity`, `WalletEntity`, `TransactionEntity`, `TransactionType`
- [x] Repositories : `UserRepository`, `WalletRepository`, `TransactionRepository`
- [x] Création automatique des tables au démarrage (`ddl-auto=update` en dev)
- [x] Projet Angular + TailwindCSS qui compile

### Périmètre S2

- [x] Services métier, mappers et DTOs (`record`) pour `user`, `wallet` et `transaction`
- [x] Controllers REST sous `/api/v1`, validation `@Valid`, pagination (`PageResponse`, taille max 100)
- [x] Dépôt et retrait avec historique des transactions, gestion des erreurs métier (solde insuffisant, modification concurrente)
- [x] Gestion globale des exceptions avec un format d'erreur unique (`ApiError`)
- [x] Documentation Swagger UI / OpenAPI
- [x] `CorsConfig`
- [x] Authentification : inscription, connexion, JWT, refresh token avec rotation, déconnexion
- [x] Autorisations : un utilisateur n'accède qu'à son propre portefeuille, l'administrateur liste tous les portefeuilles
- [x] Tests unitaires (services) et tests de la couche web et de la sécurité (controllers)

### Prévu en S3

- Écrans Angular connectés à l'API
- Interceptor Angular : sur un `401`, appel à `/auth/refresh` puis rejeu de la requête
- Gestion visuelle des erreurs, démo

## Prérequis

- Java 21
- Maven 3.9+ (ou le wrapper `mvnw` fourni)
- Docker et Docker Compose
- Node.js 20+ et Angular CLI (pour le front)

> Maven doit tourner avec le JDK 21 : vérifie `mvnw -v` (ligne `Java version`) et la variable `JAVA_HOME`.

## Configuration

Crée un fichier `.env` à la racine du projet (lu par `docker compose`) :

```dotenv
POSTGRES_USER=ton_username
POSTGRES_PASSWORD=un_mot_de_passe
POSTGRES_DB=db_koba_pay
POSTGRES_PORT=5433

ADMINER_PORT=8081

# Secret de signature des JWT : Base64, 32 octets décodés minimum
# Génération : openssl rand -base64 64   (à coller sur UNE seule ligne)
JWT_SECRET=colle_ici_le_resultat_de_la_commande

CORS_ALLOWED_ORIGINS=url_du_front
```

Règles de format : une ligne `CLE=valeur`, sans guillemets, sans espaces autour du `=`, sans `export`.

L'API lit aussi un `.env` situé dans **son dossier de lancement** (`optional:file:.env`). Si tu démarres l'API depuis `backend/`, place-y une copie du même fichier.

> Le fichier `.env` ne doit **jamais** être versionné (ajoute-le au `.gitignore`). Change les mots de passe et le secret hors développement local.

### Profils Spring

| Profil             | Usage               | Particularités                                                                                               |
| ------------------ | ------------------- | ------------------------------------------------------------------------------------------------------------ |
| `dev` (défaut)     | Développement local | Port 8082, `ddl-auto: update`, SQL affiché, identifiants BDD et secret JWT par défaut (**local uniquement**) |
| autre (production) | Déploiement         | `JWT_SECRET`, `POSTGRES_USER` et `POSTGRES_PASSWORD` **obligatoires**, aucune valeur par défaut              |

Le profil se choisit avec `SPRING_PROFILES_ACTIVE`.

### Propriétés principales (`application.yaml`)

| Propriété                                | Valeur          | Rôle                                                          |
| ---------------------------------------- | --------------- | ------------------------------------------------------------- |
| `app.jwt.secret`                         | `${JWT_SECRET}` | Clé de signature des JWT                                      |
| `app.jwt.expiration`                     | `1h`            | Durée de vie de l'`accessToken`                               |
| `app.jwt.issuer`                         | `koba-pay`      | Émetteur écrit dans le JWT (`iss`) et exigé à la vérification |
| `app.refresh-token.expiration`           | `30d`           | Durée de vie du `refreshToken`                                |
| `spring.data.web.pageable.max-page-size` | `100`           | Plafond de pagination                                         |

## Architecture

- Un package par domaine (`auth`, `user`, `wallet`, `transaction`) et un package `common` pour le code partagé.
- Chaque domaine : `controller` (`@RestController`, routes `/api/v1`), `service` (`@Service`, `@Transactional`), `repository` (`JpaRepository`), `dto` (`record`), `mapper`.
- Dépendances : controller → service → repository. Jamais l'inverse, jamais de saut.
- Les entités JPA ne sortent jamais du service : l'API expose uniquement des DTO.
- Exceptions métier dans `common.exception`, converties en réponses HTTP par un handler global.
- La sécurité (JWT, filtre, règles d'accès) est centralisée dans `common.security`.

### Structure du projet

```
backend/src/main/java/ci/architectesjuniors/koba_pay/
├── KobaPayApplication.java
├── auth/
│   ├── controller/     (AuthController : register, login, refresh, logout, me)
│   ├── service/        (AuthService, AuthServiceImpl, LoginAttemptService,
│   │                    RefreshTokenService, RefreshTokenProperties)
│   ├── repository/     (RefreshTokenRepository)
│   ├── entity/         (RefreshToken)
│   └── dto/            (RegisterRequest, LoginRequest, RefreshRequest, AuthResponse)
├── common/
│   ├── config/         (CorsConfig, OpenApiConfig)
│   ├── dto/            (PageResponse)
│   ├── exception/      (ApiError, DuplicateResourceException, InvalidCredentialsException,
│   │                    InvalidRefreshTokenException, TooManyAttemptsException, handler global...)
│   ├── security/       (SecurityConfig, JwtService, JwtProperties, JwtAuthenticationFilter,
│   │                    SecurityErrorHandler, AuthUser)
│   └── util/           (Identifiers : normalisation téléphone / email)
├── user/
│   ├── entity/         (UserEntity, Role)
│   ├── repository/     (UserRepository)
│   ├── service/        (UserService)
│   ├── controller/     (UserController)
│   ├── dto/            (UserResponse, ...)
│   └── mapper/         (UserMapper)
├── wallet/
│   ├── entity/         (WalletEntity)
│   ├── repository/     (WalletRepository)
│   ├── service/        (WalletService, WalletServiceImpl)
│   ├── controller/     (WalletController)
│   ├── security/       (WalletSecurity : le portefeuille appartient-il à l'utilisateur connecté ?)
│   └── dto/            (WalletResponse, WalletBalanceResponse, WalletOperationRequest)
└── transaction/
    ├── entity/         (TransactionEntity, TransactionType)
    ├── repository/     (TransactionRepository)
    ├── dto/            (TransactionResponse)
    └── ...             (mapper, service)
```

### Rôle des couches

| Couche       | Rôle                                                                             |
| ------------ | -------------------------------------------------------------------------------- |
| `entity`     | Classes annotées `@Entity`, mappées sur les tables PostgreSQL                    |
| `repository` | Interfaces `JpaRepository`, requêtes vers la base                                |
| `service`    | Règles métier, transactions, appelle les repositories                            |
| `controller` | Reçoit les requêtes HTTP, valide l'entrée, appelle les services, renvoie du JSON |
| `dto`        | Objets échangés avec l'extérieur (jamais les entités)                            |
| `mapper`     | Conversion entité ↔ DTO                                                          |
| `security`   | JWT, filtre d'authentification, règles d'accès                                   |

Flux d'une requête : `filtre JWT` → `controller` → `service` → `repository` → base de données.

### Modèle de données

| Table            | Colonnes principales                                                                                                                                                                 | Relations                 |
| ---------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ------------------------- |
| `users`          | `id`, `last_name`, `first_name`, `phone_number` (unique), `email` (unique), `password_hash` (BCrypt), `role` (`USER` / `ADMIN`), `created_at`                                        | 1 user ↔ 1 wallet         |
| `wallets`        | `id`, `balance` (XOF, sans décimales), `currency` (`XOF`), `user_id` (unique), `created_at`                                                                                          | 1 wallet → N transactions |
| `transactions`   | `id`, `reference` (UUID unique), `wallet_id`, `type` (`DEPOSIT` / `WITHDRAWAL`), `status` (`SUCCESS` / `PENDING` / `FAILED`), `amount`, `balance_after`, `description`, `created_at` | N transactions → 1 wallet |
| `refresh_tokens` | `id`, `token_hash` (SHA-256, unique), `user_id`, `family_id` (session), `expires_at`, `revoked`, `created_at`                                                                        | N tokens → 1 user         |

## Sécurité et authentification

### Les deux jetons

| Jeton          | Nature                             | Durée    | Usage                                                                                 |
| -------------- | ---------------------------------- | -------- | ------------------------------------------------------------------------------------- |
| `accessToken`  | JWT signé (HS256)                  | 1 h      | Envoyé à chaque requête : `Authorization: Bearer <accessToken>`                       |
| `refreshToken` | Valeur aléatoire opaque (256 bits) | 30 jours | Sert **uniquement** à obtenir un nouvel `accessToken` sans redemander le mot de passe |

### Cycle de vie de la session

1. `POST /api/v1/auth/register` ou `/login` : le client reçoit un `accessToken` et un `refreshToken`.
2. Il utilise l'`accessToken` jusqu'à ce que l'API réponde `401`.
3. Il appelle `POST /api/v1/auth/refresh` avec son `refreshToken` : il reçoit **un nouvel `accessToken` et un nouveau `refreshToken`**. L'ancien `refreshToken` devient inutilisable (rotation) : le client doit stocker le nouveau.
4. `POST /api/v1/auth/logout` révoque la session.
5. Si le `refreshToken` est invalide, expiré ou déjà utilisé : `401`, l'utilisateur doit se reconnecter.

### Mesures en place

- Mots de passe hachés avec BCrypt (coût 12), jamais stockés en clair.
- Refresh tokens stockés **hachés** (SHA-256) : une fuite de la base ne donne aucun token exploitable.
- Réutilisation d'un refresh token déjà consommé : toute la session (famille de tokens) est révoquée.
- Verrouillage du compte 15 minutes après 5 échecs de connexion (`429` avec en-tête `Retry-After`).
- Message d'erreur de connexion volontairement générique et temps de réponse équivalent si le compte n'existe pas (pas d'énumération des comptes).
- Le rôle n'est jamais fourni par le client : toute inscription crée un `USER`.
- API stateless : pas de session serveur, CSRF désactivé (jeton Bearer, pas de cookie).

### Règles d'accès

| Endpoint                                                                       | Accès                             |
| ------------------------------------------------------------------------------ | --------------------------------- |
| `POST /auth/register`, `/auth/login`, `/auth/refresh`, `/auth/logout`          | Public                            |
| Swagger (`/swagger-ui.html`, `/v3/api-docs/**`)                                | Public                            |
| `GET /wallets` (liste de tous les portefeuilles)                               | `ADMIN`                           |
| `GET /wallets/{id}`, `/balance`, `/transactions`, `POST /deposit`, `/withdraw` | Propriétaire du portefeuille      |
| `GET /wallets/by-user/{userId}`                                                | `ADMIN` ou l'utilisateur concerné |
| Tout le reste                                                                  | Utilisateur authentifié           |

## Endpoints principaux

Préfixe commun : `/api/v1`. Le détail complet (schémas, codes de réponse, essais en direct) est dans Swagger UI.

| Méthode | Route                        | Description                                              | Codes                        |
| ------- | ---------------------------- | -------------------------------------------------------- | ---------------------------- |
| POST    | `/auth/register`             | Inscription (crée le compte et son portefeuille à 0 XOF) | 201, 400, 409                |
| POST    | `/auth/login`                | Connexion par téléphone ou email                         | 200, 400, 401, 429           |
| POST    | `/auth/refresh`              | Renouvelle la session (rotation du refresh token)        | 200, 400, 401                |
| POST    | `/auth/logout`               | Révoque la session                                       | 204, 400                     |
| GET     | `/auth/me`                   | Profil de l'utilisateur connecté                         | 200, 401                     |
| GET     | `/wallets`                   | Liste paginée des portefeuilles (admin)                  | 200, 403                     |
| GET     | `/wallets/{id}`              | Détail d'un portefeuille                                 | 200, 403, 404                |
| GET     | `/wallets/{id}/balance`      | Solde courant                                            | 200, 403, 404                |
| GET     | `/wallets/{id}/transactions` | Historique paginé, du plus récent au plus ancien         | 200, 403, 404                |
| POST    | `/wallets/{id}/deposit`      | Dépôt (crédit)                                           | 201, 400, 403, 404, 409      |
| POST    | `/wallets/{id}/withdraw`     | Retrait (débit)                                          | 201, 400, 403, 404, 409, 422 |

Les routes des utilisateurs et des transactions sont documentées dans Swagger UI.

### Format des erreurs

Toutes les erreurs renvoient le même JSON (`ApiError`) :

```json
{
  "status": 401,
  "error": "Unauthorized",
  "message": "Authentification requise",
  "timestamp": "2026-10-09T10:00:00Z"
}
```

| Code | Signification                                                   |
| ---- | --------------------------------------------------------------- |
| 400  | Données invalides (validation) ou JSON mal formé                |
| 401  | Non authentifié, identifiants ou refresh token invalides        |
| 403  | Authentifié mais accès refusé (pas propriétaire, pas admin)     |
| 404  | Ressource introuvable                                           |
| 409  | Doublon (téléphone, email) ou modification concurrente du solde |
| 422  | Solde insuffisant                                               |
| 429  | Trop de tentatives de connexion (voir `Retry-After`)            |

## Lancement

1. Démarrer PostgreSQL et Adminer :

   ```bash
   docker compose up -d
   ```

   Au premier démarrage, l'initialisation de la base peut prendre un peu de temps. Vérifie que le conteneur est `healthy` :

   ```bash
   docker compose ps
   ```

2. Démarrer l'API (depuis `backend/`, avec le JDK 21 actif) :

   ```bash
   ./mvnw spring-boot:run          # Linux / macOS
   .\mvnw.cmd spring-boot:run      # Windows (PowerShell)
   ```

3. Vérifier les tables : ouvrir Adminer et contrôler la présence de `users`, `wallets`, `transactions` et `refresh_tokens`.

4. Ouvrir Swagger UI : http://localhost:8082/swagger-ui.html. Pour tester les routes protégées : appeler `/auth/login`, copier l'`accessToken`, puis cliquer sur **Authorize**.

5. Démarrer le front Angular (dossier du front) :

   ```bash
   npm install
   ng serve
   ```

## Tests

Depuis `backend/`, avec le JDK 21 actif :

```bash
.\mvnw.cmd clean test                                   # tous les tests
.\mvnw.cmd test -Dtest=AuthControllerTest               # une classe
.\mvnw.cmd test -Dtest=AuthControllerTest#login_valid_returns200WithTokens   # une méthode
```

Les rapports détaillés sont dans `target/surefire-reports/`.

| Type                                               | Exemples                                                              | Ce qui est vérifié                                            |
| -------------------------------------------------- | --------------------------------------------------------------------- | ------------------------------------------------------------- |
| Unitaires (Mockito, sans Spring)                   | `AuthServiceImplTest`, `RefreshTokenServiceTest`, `WalletServiceImpl` | Logique métier, dépendances simulées                          |
| Couche web (`@WebMvcTest`)                         | `AuthControllerTest`, `WalletController`                              | Validation, codes HTTP, format JSON                           |
| Sécurité (`@WebMvcTest` + vraie chaîne de filtres) | `WalletControllerSecurityTest`                                        | 401 sans jeton, 403 sur le portefeuille d'autrui, accès admin |

## URLs

| Service       | URL                                   |
| ------------- | ------------------------------------- |
| API           | http://localhost:8082                 |
| Swagger UI    | http://localhost:8082/swagger-ui.html |
| OpenAPI JSON  | http://localhost:8082/v3/api-docs     |
| Adminer       | http://localhost:8081                 |
| PostgreSQL    | `localhost:5433`                      |
| Front Angular | http://localhost:4200                 |

Connexion Adminer : système `PostgreSQL`, serveur `postgres`, utilisateur et mot de passe du `.env`, base `db_koba_pay`.

## Critère de fin de S2

- `docker compose up -d` : PostgreSQL `healthy`.
- `mvn spring-boot:run` : l'API démarre sans erreur sur le port 8082.
- Swagger UI affiche et permet de tester tous les endpoints.
- Inscription, connexion, refresh et déconnexion fonctionnent.
- Un utilisateur ne peut pas lire ni créditer le portefeuille d'un autre (`403`).
- `mvnw clean test` : tous les tests passent.

## Arrêt

```bash
docker compose down        # arrête les conteneurs (données conservées)
docker compose down -v     # arrête et supprime aussi les données
```
