# Koba-Pay

Super-App **Mobile Money** : une application de paiement complète avec une **API REST** (Spring Boot + PostgreSQL) et un **front-end Angular** (TailwindCSS).

Un utilisateur peut créer un compte, se connecter, **déposer**, **retirer** et **transférer** de l'argent. Un administrateur peut superviser les utilisateurs et les transactions, et **annuler un transfert** fait par erreur.

> **État actuel : Sprint 3 terminé (Semaine 3) : application complète, front Angular connecté à l'API, démo prête.**

---

## Sommaire

1. [Démonstration en images](#démonstration-en-images)
2. [Ce que fait l'application](#ce-que-fait-lapplication)
3. [Avancement des sprints](#avancement-des-sprints)
4. [Prérequis](#prérequis)
5. [Configuration](#configuration)
6. [Architecture du backend](#architecture-du-backend)
7. [Sécurité et authentification](#sécurité-et-authentification)
8. [Endpoints principaux](#endpoints-principaux)
9. [Le front-end Angular](#le-front-end-angular)
10. [Lancement pas à pas](#lancement-pas-à-pas)
11. [Tests](#tests)
12. [URLs utiles](#urls-utiles)
13. [Arrêt](#arrêt)

---

## Démonstration en images

### Page de connexion

![Page de connexion](docs/screenshots/kobapay_login.png)

### Page d'inscription

![Page d'inscription](docs/screenshots/kobapay_register.png)

### Accueil du client : portefeuille et opérations

![Accueil client : portefeuille](docs/screenshots/kobapay_wallet.png)

---

## Ce que fait l'application

### Pour un client

- Créer un compte (le portefeuille est créé automatiquement, solde de départ : **0 XOF**).
- Se connecter par numéro de téléphone ou par email.
- Voir son **solde** et son **portefeuille**.
- Faire un **dépôt** et un **retrait**.
- Faire un **transfert** d'argent vers un autre utilisateur, en saisissant son **numéro de téléphone**.
- Consulter la page **Mes transactions** : uniquement ses propres transactions.
- Voir des messages clairs en cas de problème (solde insuffisant, numéro inconnu, session expirée...).

### Pour un administrateur

- Tableau de bord d'administration.
- Liste et recherche des **utilisateurs**.
- Liste des **transactions** avec recherche et filtre par type.
- **Annulation d'un transfert** : si un client s'est trompé de numéro et contacte le service client, l'administrateur identifie l'utilisateur, consulte sa **dernière transaction** et l'annule. L'expéditeur **récupère son argent**.

---

## Avancement des sprints

| Sprint | Contenu                                                                                                                                      | Statut  |
| ------ | -------------------------------------------------------------------------------------------------------------------------------------------- | ------- |
| S1     | `docker-compose` PostgreSQL, entités JPA, repositories, init Angular + TailwindCSS                                                           | Terminé |
| S2     | Services métier (création, dépôt, retrait), controllers REST, DTOs, `@Valid`, Swagger UI, authentification JWT, tests                        | Terminé |
| S3     | Écrans Angular connectés à l'API, gestion visuelle des erreurs, transfert d'argent, annulation d'un transfert par l'admin, tests front, démo | Terminé |

### Périmètre S1 : Fondations et modélisation

- [x] `docker-compose` : PostgreSQL + Adminer
- [x] Backend Spring Boot initialisé et connecté à PostgreSQL
- [x] Entités : `UserEntity`, `WalletEntity`, `TransactionEntity`, `TransactionType`
- [x] Repositories : `UserRepository`, `WalletRepository`, `TransactionRepository`
- [x] Création automatique des tables au démarrage (`ddl-auto=update` en profil `dev`, `validate` en `prod`)
- [x] Projet Angular + TailwindCSS qui compile

### Périmètre S2 : Couche métier et API REST

- [x] Services métier, mappers et DTOs (`record`) pour `user`, `wallet` et `transaction`
- [x] Controllers REST sous `/api/v1`, validation `@Valid`, pagination (`PageResponse`, taille max 100)
- [x] Dépôt et retrait avec historique des transactions, gestion des erreurs métier (solde insuffisant, modification concurrente)
- [x] Gestion globale des exceptions avec un format d'erreur unique (`ApiError`)
- [x] Documentation Swagger UI / OpenAPI
- [x] `CorsConfig`
- [x] Authentification : inscription, connexion, JWT, refresh token avec rotation, déconnexion
- [x] Autorisations : un utilisateur n'accède qu'à son propre portefeuille, l'administrateur liste tous les portefeuilles
- [x] Tests unitaires (services) et tests de la couche web et de la sécurité (controllers)

### Périmètre S3 : Intégration front-end et soutenance

**Écrans et intégration**

- [x] Formulaire d'**inscription** et de **connexion** connectés à l'API
- [x] **Dashboard** du client : solde et portefeuille
- [x] Pages **dépôt** et **retrait**
- [x] Page **transfert** d'argent par numéro de téléphone (`POST /api/v1/transfers`)
- [x] Page **Mes transactions** (le client ne voit que les siennes)
- [x] Espace **administrateur** : tableau de bord, utilisateurs, transactions
- [x] **Annulation d'un transfert** par l'administrateur (backend + frontend)

**Expérience utilisateur et gestion des erreurs**

- [x] Messages d'alerte visuels (**toasts**), par exemple « solde insuffisant »
- [x] **Loader** pendant les appels à l'API et **skeleton** pendant le chargement des listes
- [x] Interceptor Angular : sur un `401`, appel à `/auth/refresh` puis rejeu de la requête
- [x] Sidebar du client harmonisée avec celle de l'administrateur (fond vert foncé)

**Qualité et configuration**

- [x] URL du backend dans un **fichier de configuration JSON** chargé au démarrage : on change d'environnement sans reconstruire l'application
- [x] Imports par **alias `@/`** (aucun import relatif)
- [x] **Tests unitaires du front** : dépôt, retrait, opérations, transactions, pages admin, authentification
- [x] Tests du backend mis à jour (filtres de recherche, `@PreAuthorize` admin / propriétaire)
- [x] Démo complète de l'application

---

## Prérequis

- Java 21
- Maven 3.9+ (ou le wrapper `mvnw` fourni)
- Docker et Docker Compose
- Node.js 20+ et Angular CLI (pour le front)

> Maven doit tourner avec le JDK 21 : vérifie `mvnw -v` (ligne `Java version`) et la variable `JAVA_HOME`.

---

## Configuration

### Organisation du dépôt

```
Koba-pay/
├── .env                 (secrets locaux, jamais versionné)
├── .env.example         (modèle versionné)
├── backend/             (API Spring Boot + Dockerfile)
├── postman/             (Test postman)
├── frontend/            (Angular + Dockerfile)
└── docs/
    └── screenshots/     (Captures d'ecrans)
    └── swagger    (Documentation swagger en json)
└── docker/
    └── compose.yaml     (PostgreSQL, Adminer, backend, frontend)

```

Le fichier compose est dans `docker/` alors que le `.env` est à la racine. Il faut donc **toujours** passer les deux options à Docker Compose :

```bash
docker compose --env-file .env -f docker/compose.yaml <commande>
```

Sans `--env-file .env`, Compose cherche le `.env` dans `docker/`, ne trouve pas ton fichier et retombe sur les valeurs par défaut (profil `dev`, par exemple).

### Backend

Copie `.env.example` en `.env` **à la racine du projet**. Ce fichier est lu par `docker compose` (grâce à `--env-file .env`) **et** par l'API en lancement local (imports `optional:file:.env` et `optional:file:../.env`), que tu la lances depuis la racine ou depuis `backend/`.

```dotenv
# --- Profil Spring : OBLIGATOIRE ("dev" ou "prod") ---
# Les deux lignes doivent avoir la MÊME valeur.
# Lu par Spring en lancement local (IDE / mvn)
spring.profiles.active=dev
# Lu par Docker Compose (conteneurs)
SPRING_PROFILES_ACTIVE=dev

# --- Base de données (docker-compose + profil dev) ---
POSTGRES_DB=db_koba_pay
POSTGRES_PORT=5432
POSTGRES_USER=ton_username
POSTGRES_PASSWORD=un_mot_de_passe
ADMINER_PORT=8081

# --- JWT (Base64, 32 octets décodés minimum) ---
# Génération : openssl rand -base64 48   (à coller sur UNE seule ligne)
# En lancement local dev, tu peux laisser la ligne commentée (clé de développement).
# Avec Docker Compose, JWT_SECRET est OBLIGATOIRE, même en dev.
# JWT_SECRET=

# --- CORS ---
CORS_ALLOWED_ORIGINS=http://localhost:4200

# --- Requis uniquement avec le profil prod en lancement local ---
# (avec Docker Compose, l'URL de la base est fournie par le compose)
# DB_URL=jdbc:postgresql://localhost:5432/db_koba_pay
```

Règles de format :

- Une ligne `CLE=valeur`, sans guillemets, sans espaces autour du `=`, sans `export`.
- Le profil s'écrit **deux fois, avec la même valeur** : `SPRING_PROFILES_ACTIVE` (lu par Docker Compose) et `spring.profiles.active` (lu par Spring en lancement local). Si tu n'en changes qu'une, les deux modes ne démarrent pas avec le même profil.
- **Pas de valeur vide** : `JWT_SECRET=` définit la propriété à vide et écrase la valeur par défaut du profil `dev`, ce qui fait échouer le démarrage. Remplis la ligne ou commente-la.
- Une variable définie ailleurs (configuration IntelliJ, `-Dspring.profiles.active`, variable système, variable déjà définie dans le terminal) est prioritaire sur le `.env`.

> Le fichier `.env` ne doit **jamais** être versionné (ajoute-le au `.gitignore`). Seul `.env.example` est commité.

### Front-end

L'URL de l'API n'est pas écrite dans le code : elle est lue dans un **fichier JSON de configuration** chargé au démarrage de l'application. Pour pointer vers un autre backend (test, production), il suffit de modifier ce fichier, **sans reconstruire** le front.

Exemple de contenu :

```json
{
  "apiUrl": "http://localhost:8080/api/v1"
}
```

> Adapte le nom et l'emplacement du fichier à ton projet (par exemple `public/config.json`).

### Ports

Les ports sont les mêmes quel que soit le profil :

| Service       | Port (machine) | Remarque                                                          |
| ------------- | -------------- | ----------------------------------------------------------------- |
| API           | 8080           | Fixé dans `application.yaml`, identique en `dev` et en `prod`     |
| Front Angular | 4200           |                                                                   |
| PostgreSQL    | 5432           | Modifiable avec `POSTGRES_PORT` si ce port est déjà pris          |
| Adminer       | 8081           | Pas 8080, déjà utilisé par l'API (modifiable avec `ADMINER_PORT`) |

### Profils Spring

Le profil est **obligatoire** : il n'y a plus de valeur par défaut côté Spring. Sans profil, l'API refuse de démarrer, ce qui évite de tourner en prod avec la configuration de dev. (Côté Docker Compose, la valeur par défaut est `dev` si `SPRING_PROFILES_ACTIVE` n'est pas trouvée, d'où l'importance de `--env-file .env`.)

| Fichier                 | Rôle                                                           |
| ----------------------- | -------------------------------------------------------------- |
| `application.yaml`      | Socle commun, **aucune valeur par défaut sensible**            |
| `application-dev.yaml`  | Confort local : valeurs par défaut, SQL affiché, Swagger, logs |
| `application-prod.yaml` | Strict : tout vient des variables d'environnement              |

| Profil | Usage               | Particularités                                                                                                                                                                                |
| ------ | ------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `dev`  | Développement local | Port 8080, `ddl-auto: update`, SQL affiché, Swagger UI actif, identifiants BDD, secret JWT et CORS par défaut (**local uniquement**), logs de sécurité en `DEBUG`                             |
| `prod` | Déploiement         | Port 8080 (comme en `dev`), `ddl-auto: validate`, aucun SQL affiché, Swagger/OpenAPI **désactivés**, `OpenApiConfig` non chargé, aucune valeur par défaut (variables obligatoires ci-dessous) |

**Variables obligatoires en `prod`** : `DB_URL`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `JWT_SECRET`, `CORS_ALLOWED_ORIGINS`. Avec Docker Compose, `DB_URL` n'est pas à fournir : le compose passe l'URL de la base (`postgres:5432`) lui-même.

#### Passer de dev à prod

- **En local (IDE / mvn)** : change `spring.profiles.active=dev` en `prod` dans le `.env`, et renseigne les variables obligatoires ci-dessus. Au démarrage, vérifie la ligne de log `The following 1 profile is active: "prod"`.
- **Avec Docker Compose** : change `SPRING_PROFILES_ACTIVE=dev` en `prod` dans le `.env`, puis recrée le backend :

  ```bash
  docker compose --env-file .env -f docker/compose.yaml up -d --build --force-recreate backend
  docker compose --env-file .env -f docker/compose.yaml logs backend | Select-String "profile is active"
  ```

  Le port reste 8080, le front n'a donc rien à changer. Pour tester `prod` sans modifier le `.env` : `SPRING_PROFILES_ACTIVE=prod docker compose ...` (variable du shell, prioritaire sur le `.env`).

- **Sur un serveur** : pas de fichier `.env`. Définis de vraies variables d'environnement (Docker, systemd, plateforme d'hébergement), dont `SPRING_PROFILES_ACTIVE=prod`.
- **Secret JWT de prod** : génère-en un nouveau (`openssl rand -base64 48`). La clé de `application-dev.yaml` est versionnée donc publique : ne la réutilise jamais en production.

#### Éléments réservés au développement

Tout ce qui ne doit pas exister en production est annoté `@Profile("dev")` (par exemple `OpenApiConfig`), et les routes Swagger ne sont ouvertes dans `SecurityConfig` qu'en profil `dev`. Les endpoints ou composants de debug futurs suivent la même règle.

#### Schéma de base de données (`ddl-auto`)

| Valeur     | Usage                                                                                            |
| ---------- | ------------------------------------------------------------------------------------------------ |
| `update`   | **Dev uniquement.** Crée et complète les tables, mais ne gère pas les renommages ni suppressions |
| `validate` | **Prod.** Vérifie que le schéma correspond aux entités sans rien modifier                        |

> En `prod`, `validate` échoue si une table attendue manque (par exemple `refresh_tokens`). Pour tester la prod en local, lance d'abord une fois en `dev` pour créer le schéma. Pour un vrai déploiement, prévois des migrations versionnées (Flyway).

### Propriétés principales (`application.yaml`)

| Propriété                                | Valeur          | Rôle                                                          |
| ---------------------------------------- | --------------- | ------------------------------------------------------------- |
| `server.port`                            | `8080`          | Port de l'API (identique en `dev` et en `prod`)               |
| `app.jwt.secret`                         | `${JWT_SECRET}` | Clé de signature des JWT                                      |
| `app.jwt.expiration`                     | `1h`            | Durée de vie de l'`accessToken`                               |
| `app.jwt.issuer`                         | `koba-pay`      | Émetteur écrit dans le JWT (`iss`) et exigé à la vérification |
| `app.refresh-token.expiration`           | `30d`           | Durée de vie du `refreshToken`                                |
| `spring.data.web.pageable.max-page-size` | `100`           | Plafond de pagination                                         |

---

## Architecture du backend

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
│   ├── config/         (CorsConfig, OpenApiConfig : profil dev uniquement)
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
    ├── dto/            (TransactionResponse, TransferRequest, ...)
    └── ...             (mapper, service, controller : transferts et annulation)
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

| Table            | Colonnes principales                                                                                                                                      | Relations                 |
| ---------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------- |
| `users`          | `id`, `last_name`, `first_name`, `phone_number` (unique), `email` (unique), `password_hash` (BCrypt), `role` (`USER` / `ADMIN`), `created_at`             | 1 user ↔ 1 wallet         |
| `wallets`        | `id`, `balance` (XOF, sans décimales), `currency` (`XOF`), `user_id` (unique), `created_at`                                                               | 1 wallet → N transactions |
| `transactions`   | `id`, `reference` (UUID unique), `wallet_id`, `type`, `status` (`SUCCESS` / `PENDING` / `FAILED`), `amount`, `balance_after`, `description`, `created_at` | N transactions → 1 wallet |
| `refresh_tokens` | `id`, `token_hash` (SHA-256, unique), `user_id`, `family_id` (session), `expires_at`, `revoked`, `created_at`                                             | N tokens → 1 user         |

---

## Sécurité et authentification

### Les deux jetons

| Jeton          | Nature                             | Durée    | Usage                                                                                 |
| -------------- | ---------------------------------- | -------- | ------------------------------------------------------------------------------------- |
| `accessToken`  | JWT signé (HS256)                  | 1 h      | Envoyé à chaque requête : `Authorization: Bearer <accessToken>`                       |
| `refreshToken` | Valeur aléatoire opaque (256 bits) | 30 jours | Sert **uniquement** à obtenir un nouvel `accessToken` sans redemander le mot de passe |

### Cycle de vie de la session

1. `POST /api/v1/auth/register` ou `/login` : le client reçoit un `accessToken` et un `refreshToken`.
2. Il utilise l'`accessToken` jusqu'à ce que l'API réponde `401`.
3. Il appelle `POST /api/v1/auth/refresh` avec son `refreshToken` : il reçoit **un nouvel `accessToken` et un nouveau `refreshToken`**. L'ancien devient inutilisable (rotation) : le client doit stocker le nouveau. Côté Angular, c'est l'**interceptor** qui le fait automatiquement.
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
- Côté front, le jeton est conservé dans le `localStorage` (choix assumé pour un projet de cette taille).

### Règles d'accès

| Endpoint                                                                       | Accès                                            |
| ------------------------------------------------------------------------------ | ------------------------------------------------ |
| `POST /auth/register`, `/auth/login`, `/auth/refresh`, `/auth/logout`          | Public                                           |
| Swagger (`/swagger-ui.html`, `/v3/api-docs/**`)                                | Public en `dev` uniquement (désactivé en `prod`) |
| `GET /wallets` (liste de tous les portefeuilles)                               | `ADMIN`                                          |
| `GET /wallets/{id}`, `/balance`, `/transactions`, `POST /deposit`, `/withdraw` | Propriétaire du portefeuille                     |
| `GET /wallets/by-user/{userId}`                                                | `ADMIN` ou l'utilisateur concerné                |
| `POST /transfers`                                                              | Utilisateur authentifié                          |
| Annulation d'un transfert                                                      | `ADMIN`                                          |
| Tout le reste                                                                  | Utilisateur authentifié                          |

---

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
| POST    | `/transfers`                 | Transfert vers un autre utilisateur (par téléphone)      | 201, 400, 404, 422           |

Les routes des utilisateurs, des transactions et de l'annulation d'un transfert par l'administrateur sont documentées dans Swagger UI.

### Exemple : faire un transfert

Corps de la requête `POST /api/v1/transfers` :

```json
{
  "recipientPhoneNumber": "0707070707",
  "amount": 5000,
  "description": "Remboursement"
}
```

### Comment fonctionne l'annulation d'un transfert ?

1. Un client se trompe de numéro et appelle le service client.
2. L'administrateur **identifie l'utilisateur** dans l'espace admin.
3. Il consulte sa **dernière transaction**. Seule la dernière transaction de l'expéditeur peut être annulée.
4. Il **annule** le transfert : l'argent est rendu à l'expéditeur et l'opération est tracée dans l'historique.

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

Côté front, chaque code est traduit en **message clair** affiché dans un toast (par exemple : « Solde insuffisant »).

---

## Le front-end Angular

Application **Angular** avec **TailwindCSS**, construite selon les bonnes pratiques Angular récentes (composants autonomes, services, guards, interceptors).

### Écrans

| Espace | Écran                      | Rôle                                        |
| ------ | -------------------------- | ------------------------------------------- |
| Public | Connexion                  | Se connecter par téléphone ou email         |
| Public | Inscription                | Créer un compte                             |
| Client | Mon portefeuille (accueil) | Voir le solde et les infos du portefeuille  |
| Client | Opérations                 | Dépôt et retrait                            |
| Client | Transfert                  | Envoyer de l'argent à un autre utilisateur  |
| Client | Mes transactions           | Historique personnel                        |
| Admin  | Tableau de bord            | Vue d'ensemble                              |
| Admin  | Utilisateurs               | Lister et rechercher les utilisateurs       |
| Admin  | Transactions               | Lister, filtrer et **annuler un transfert** |

### Principes du code

- **Alias `@/`** pour tous les imports (exemple : `@/core/...`). Aucun import relatif.
- Variables, méthodes et commentaires **en anglais**, avec des noms explicites.
- **Guards** : les pages client et admin sont protégées selon la connexion et le rôle.
- **Interceptor HTTP** : ajoute le jeton à chaque requête et gère le `401` (refresh automatique, puis rejeu de la requête).
- **Composants génériques** : toasts (messages), loader, skeleton.
- Design system **Tailwind** : la sidebar du client et celle de l'administrateur partagent le même style (fond vert foncé).

---

## Lancement pas à pas

Toutes les commandes Docker Compose se lancent **depuis la racine du projet**, avec `--env-file .env -f docker/compose.yaml` (voir [Organisation du dépôt](#organisation-du-dépôt)).

Il y a deux façons de lancer le projet.

### Option A : tout dans Docker (base de données, API et front)

1. Vérifier le `.env` : `SPRING_PROFILES_ACTIVE`, les identifiants PostgreSQL et `JWT_SECRET` (obligatoire avec Docker Compose).

2. Construire et démarrer les quatre services :

   ```bash
   docker compose --env-file .env -f docker/compose.yaml up -d --build
   ```

3. Suivre l'état des conteneurs :

   ```bash
   docker compose --env-file .env -f docker/compose.yaml ps
   ```

   Le backend passe de `starting` à `healthy` quand l'endpoint Actuator `/actuator/health/readiness` répond. Le premier démarrage peut prendre jusqu'à 2 minutes. Le front ne démarre qu'une fois le backend `healthy`.

4. Contrôler le profil réellement actif dans le conteneur :

   ```bash
   docker compose --env-file .env -f docker/compose.yaml logs backend | Select-String "profile is active"
   ```

5. Ouvrir http://localhost:4200, créer un compte, puis tester dépôt, retrait et transfert. En profil `dev`, Swagger UI est sur http://localhost:8080/swagger-ui.html.

### Option B : développement local (base dans Docker, API et front en local)

1. Démarrer uniquement PostgreSQL et Adminer :

   ```bash
   docker compose --env-file .env -f docker/compose.yaml up -d postgres adminer
   docker compose --env-file .env -f docker/compose.yaml ps
   ```

   Vérifie que PostgreSQL est `healthy`. Ne démarre pas les services `backend` et `frontend` du compose en même temps que ton API et ton `ng serve` locaux : ils utiliseraient les mêmes ports (8080 et 4200).

2. Vérifier que les deux lignes de profil du `.env` valent `dev`, puis démarrer l'API (depuis `backend/`, avec le JDK 21 actif) :

   ```bash
   ./mvnw spring-boot:run          # Linux / macOS
   .\mvnw.cmd spring-boot:run      # Windows (PowerShell)
   ```

   Dans le log, contrôle la ligne `The following 1 profile is active: "dev"` et le port 8080.

3. Vérifier les tables : ouvrir Adminer (http://localhost:8081) et contrôler la présence de `users`, `wallets`, `transactions` et `refresh_tokens`.

4. Ouvrir Swagger UI (profil `dev` uniquement) : http://localhost:8080/swagger-ui.html. Pour tester les routes protégées : appeler `/auth/login`, copier l'`accessToken`, puis cliquer sur **Authorize**.

5. Démarrer le front Angular (dossier du front) :

   ```bash
   npm install
   ng serve
   ```

6. Ouvrir http://localhost:4200, créer un compte, puis tester dépôt, retrait et transfert.

> **Tester l'administration** : un compte créé via l'inscription est toujours `USER`. Pour obtenir un compte `ADMIN` en local, passe le champ `role` à `ADMIN` directement dans la table `users` via Adminer.

---

## Tests

### Backend

Depuis `backend/`, avec le JDK 21 actif :

```bash
.\mvnw.cmd clean test                                   # tous les tests
.\mvnw.cmd test -Dtest=AuthControllerTest               # une classe
.\mvnw.cmd test -Dtest=AuthControllerTest#login_valid_returns200WithTokens   # une méthode
```

Les rapports détaillés sont dans `target/surefire-reports/`.

| Type                                               | Exemples                                                                  | Ce qui est vérifié                                            |
| -------------------------------------------------- | ------------------------------------------------------------------------- | ------------------------------------------------------------- |
| Unitaires (Mockito, sans Spring)                   | `AuthServiceImplTest`, `RefreshTokenServiceTest`, `WalletServiceImplTest` | Logique métier, dépendances simulées                          |
| Couche web (`@WebMvcTest`)                         | `AuthControllerTest`, `WalletControllerTest`                              | Validation, codes HTTP, format JSON                           |
| Sécurité (`@WebMvcTest` + vraie chaîne de filtres) | `WalletControllerSecurityTest`                                            | 401 sans jeton, 403 sur le portefeuille d'autrui, accès admin |

### Frontend

Depuis le dossier du front :

```bash
ng test
```

Chaque fichier `.spec.ts` se trouve **à côté du composant** qu'il teste (même dossier que le `.ts` et le `.html`).

| Zone testée      | Pages / services concernés                                      |
| ---------------- | --------------------------------------------------------------- |
| Client           | Mon portefeuille, opérations (dépôt, retrait), Mes transactions |
| Administration   | Utilisateurs, transactions, tableau de bord                     |
| Authentification | Formulaires de connexion et d'inscription                       |

---

## URLs utiles

| Service          | URL                                             |
| ---------------- | ----------------------------------------------- |
| API              | http://localhost:8080                           |
| Swagger UI       | http://localhost:8080/swagger-ui.html           |
| OpenAPI JSON     | http://localhost:8080/v3/api-docs               |
| Santé (Actuator) | http://localhost:8080/actuator/health/readiness |
| Adminer          | http://localhost:8081                           |
| PostgreSQL       | `localhost:5432`                                |
| Front Angular    | http://localhost:4200                           |

> Swagger UI et OpenAPI JSON ne sont disponibles qu'en profil `dev`. Le port de l'API est 8080 en `dev` comme en `prod`.

Connexion Adminer : système `PostgreSQL`, serveur `postgres`, utilisateur et mot de passe du `.env`, base `db_koba_pay`.

---

## Critères de fin de S3 (démo)

- `docker compose --env-file .env -f docker/compose.yaml up -d` : PostgreSQL `healthy`, puis backend `healthy`.
- L'API démarre sans erreur en profil `dev` sur le port 8080 et Swagger UI affiche tous les endpoints.
- Le front démarre sur le port 4200 (`ng serve` ou conteneur Docker).
- Inscription, connexion et déconnexion fonctionnent depuis le front.
- Le dashboard affiche le solde ; dépôt, retrait et transfert mettent le solde à jour.
- Un retrait ou un transfert supérieur au solde affiche une alerte « solde insuffisant ».
- Un client ne voit que ses propres transactions.
- Un administrateur peut annuler le dernier transfert d'un utilisateur, qui récupère son argent.
- Les tests backend et frontend passent.

---

## Arrêt

```bash

# le compose à la racine
docker compose down        # arrête les conteneurs (données conservées)
docker compose down -v     # arrête et supprime aussi les données

# le compose dans docker/
docker compose --env-file .env -f docker/compose.yaml down        # arrête les conteneurs (données conservées)
docker compose --env-file .env -f docker/compose.yaml down -v     # arrête et supprime aussi les données
```
