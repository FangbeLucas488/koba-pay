# Koba-Pay

Super-App Mobile Money : API REST de paiement développée avec Spring Boot, PostgreSQL et front Angular.

> **État actuel : Sprint 1 (Semaine 1) — Fondations & Modélisation.**
> Le périmètre livré est limité à l'infrastructure, au modèle de données JPA et à l'initialisation du front. Les services, controllers, DTOs et Swagger arrivent au Sprint 2.

## Avancement

| Sprint | Contenu                                                                                  | Statut   |
| ------ | ---------------------------------------------------------------------------------------- | -------- |
| S1     | `docker-compose` PostgreSQL, entités JPA, repositories, init Angular + TailwindCSS       | En cours |
| S2     | Services métier (création, dépôt, retrait), controllers REST, DTOs, `@Valid`, Swagger UI | À venir  |
| S3     | Écrans Angular connectés à l'API, gestion visuelle des erreurs, démo                     | À venir  |

### Périmètre S1

- [x] `docker-compose.yml` : PostgreSQL + Adminer
- [x] Backend Spring Boot initialisé et connecté à PostgreSQL
- [x] Entités : `UserEntity`, `WalletEntity`, `TransactionEntity`, `TransactionType`
- [x] Repositories : `UserRepository`, `WalletRepository`, `TransactionRepository`
- [x] Création automatique des tables au démarrage (`ddl-auto=update`)
- [x] Projet Angular + TailwindCSS qui compile

### Hors périmètre S1 (prévu en S2 / S3)

- Services, mappers, DTOs, validation `@Valid` : **S2**
- Controllers REST, Swagger UI, gestion globale des exceptions : **S2**
- `CorsConfig` et écrans Angular connectés à l'API : **S3**

## Prérequis

- Java 25
- Maven 3.9+
- Docker et Docker Compose
- Node.js 20+ et Angular CLI (pour le front)

## Configuration

Crée un fichier `.env` à la racine du projet :

```dotenv
POSTGRES_USER=ton_username
POSTGRES_PASSWORD=un_mot_de_passe
POSTGRES_DB=db_koba_pay
POSTGRES_PORT=5433

ADMINER_PORT=8081
```

> Le fichier `.env` ne doit pas être versionné. Change le mot de passe hors développement local.

## Architecture à venir

- Un package par domaine (`user`, `wallet`, `transaction`)
- Chaque domaine : `controller` (`@RestController`, routes `/api`), `service` (`@Service`, `@Transactional`), `repository` (`JpaRepository`), `dto` (`record`), `mapper`.
- Dépendances : controller → service → repository. Jamais l'inverse, jamais de saut.
- Les entités JPA ne sortent jamais du service : l'API expose uniquement des DTO.
- Exceptions métier dans `common.exception`.

### Structure du projet

Légende : ✅ présent en S1 · ⏳ prévu en S2 · 🕒 prévu en S3

```
src/main/java/com/kobapay/koba_pay_api/
├── KobaPayApiApplication.java                          ✅
├── common/
│   ├── config/         (CorsConfig)                    🕒
│   └── exception/      (BusinessException)             ⏳
├── user/
│   ├── entity/         (UserEntity)                    ✅
│   ├── repository/     (UserRepository)                ✅
│   ├── service/        (UserService)                   ⏳
│   ├── controller/     (UserController)                ⏳
│   ├── dto/            (UserRequest / UserResponse)    ⏳
│   └── mapper/         (UserMapper — manuel)           ⏳
├── wallet/
│   ├── entity/         (WalletEntity)                  ✅
│   ├── repository/     (WalletRepository)              ✅
│   ├── service/        (WalletService)                 ⏳
│   ├── controller/     (WalletController)              ⏳
│   ├── dto/            (WalletResponse — record)       ⏳
│   └── mapper/         (WalletMapper — manuel)         ⏳
├── transaction/
│   ├── entity/         (TransactionEntity, TransactionType)  ✅
│   ├── repository/     (TransactionRepository)         ✅
│   ├── service/        (TransactionService)            ⏳
│   ├── controller/     (TransactionController)         ⏳
│   ├── dto/            (TransactionRequest / TransactionResponse) ⏳
│   └── mapper/         (TransactionMapper — manuel)    ⏳
└── ... (tests, ressources, application.properties)
```

### Rôle des couches

| Couche       | Rôle                                                                      |
| ------------ | ------------------------------------------------------------------------- |
| `entity`     | Classes annotées `@Entity`, mappées sur les tables PostgreSQL             |
| `repository` | Interfaces `JpaRepository`, requêtes vers la base                         |
| `service`    | Règles métier, appelle les repositories                                   |
| `controller` | Reçoit les requêtes HTTP, appelle les services, renvoie les réponses JSON |

Flux d'une requête : `controller` → `service` → `repository` → base de données.

### Modèle de données (Semaine 1)

| Table          | Colonnes principales                                                                                                                                                                | Relations                 |
| -------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------- |
| `users`        | `id`, `last_name`, `first_name`, `phone_number` (unique), `email` (unique), `created_at`                                                                                            | 1 user ↔ 1 wallet         |
| `wallets`      | `id`, `balance` (XOF, sans décimales), `currency` (`XOF`), `user_id` (unique), `created_at`                                                                                         | 1 wallet → N transactions |
| `transactions` | `id`, `reference` (UUID unique), `wallet_id`, `type` (`DEPOSIT` / `WITHDRAWAL`), `status` (`SUCCESS` / `PENDING`, `FAILED`) ,`amount`, `balance_after`, `description`, `created_at` | N transactions → 1 wallet |

## Lancement

1. Démarrer PostgreSQL et Adminer :

   ```bash
   docker compose up -d
   ```

   Au premier démarrage, l'initialisation de la base peut prendre un peu de temps. Vérifie que le conteneur est `healthy` :

   ```bash
   docker compose ps
   ```

2. Démarrer l'API (depuis la racine du projet, là où se trouve le `.env`) :

   ```bash
   mvn spring-boot:run
   ```

3. Vérifier la création des tables (S1) : ouvrir Adminer et contrôler la présence de `users`, `wallets` et `transactions`.

4. Démarrer le front Angular (dossier du front) :

   ```bash
   npm install
   ng serve
   ```

## URLs

| Service       | URL                   | Disponible dès                      |
| ------------- | --------------------- | ----------------------------------- |
| API           | http://localhost:8082 | S1 (démarrage seul, aucun endpoint) |
| Adminer       | http://localhost:8081 | S1                                  |
| PostgreSQL    | `localhost:5433`      | S1                                  |
| Front Angular | http://localhost:4200 | S1                                  |

Connexion Adminer : système `PostgreSQL`, serveur `postgres`, utilisateur et mot de passe du `.env`, base `db_koba_pay`.

## Critère de fin de S1

- `docker compose up -d` : PostgreSQL `healthy`.
- `mvn spring-boot:run` : l'API démarre sans erreur.
- Les tables `users`, `wallets` et `transactions` existent en base.
- `ng serve` : le front s'affiche avec TailwindCSS actif.

## Arrêt

```bash
docker compose down        # arrête les conteneurs (données conservées)
docker compose down -v     # arrête et supprime aussi les données
```
