# Koba-Pay

Koba-Pay is a modular monolith with an Angular development UI and a Spring Boot 4.1.1 API.

## Project metadata

- Maven group: `ci.architectjuniors`
- Maven artifact: `kaba-pay`
- Java package: `ci.architectjuniors.kobapay`
- Java: 21
- Packaging: executable JAR
- Spring configuration: YAML

## Run locally

Start PostgreSQL from this directory:

```powershell
docker compose up -d postgres
```

The database uses the named Docker volume `koba-pay_pgdata`. `docker compose down` stops the containers while preserving database contents. Do not use `docker compose down --volumes` or `docker volume rm koba-pay_pgdata` unless you intend to delete the local database.

Run the backend from `backend` (copy `.env.example` to `.env` there only if you need local overrides):

```powershell
Set-Location backend
mvn clean verify
mvn spring-boot:run
```

If Maven is not on `PATH`, replace `mvn` with the full path to your `mvn.cmd`, for example `& 'C:\apache-maven-3.10.0\bin\mvn.cmd' spring-boot:run`.

In another terminal, run the Angular UI:

```powershell
Set-Location frontend
npm install
npm start
```

Open <http://localhost:4200>. The API is at <http://localhost:8080>; OpenAPI JSON is at <http://localhost:8080/v3/api-docs> and Swagger UI is at <http://localhost:8080/swagger-ui.html>.

## Branch workflow

Keep each independent feature on its own `feature/<short-name>` branch, created from `main`. Use a separate `fix/<short-name>` branch for a focused bug fix. Merge a finished branch into `main` only after review and verification.

## Commandes pour lancer le projet

Voici les commandes pour le dépôt local C:\Users\user\Documents\Projet web Koba_Pay\koba-pay. Nous devons ouvrir trois terminaux PowerShell dans VS Code.
1. Base de données — démarre d’abord Docker Desktop, puis :
cd "C:\Users\user\Documents\Projet web Koba_Pay\koba-pay"
docker compose up -d postgres
docker compose ps
2. API backend :
cd "C:\Users\user\Documents\Projet web Koba_Pay\koba-pay\backend"
& "C:\apache-maven-3.10.0\bin\mvn.cmd" spring-boot:run
3. Interface frontend :
cd "C:\Users\user\Documents\Projet web Koba_Pay\koba-pay\frontend"
npm start

Si npm start signale des dépendances manquantes, lance npm install dans frontend, puis relance npm start