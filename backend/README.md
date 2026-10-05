# Koba-Pay backend

## Requirements

- Java 21
- PostgreSQL 16, started locally or through the repository's Docker Compose service
- Maven 3.9 or later

## Start PostgreSQL

From the Koba-Pay project root, open Docker Desktop and wait until its engine is running, then run:

```powershell
docker compose up -d postgres
docker compose ps
```

If Docker Desktop is unavailable, install PostgreSQL locally and set `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` in `backend/.env` to match that instance.

## Run the API

Open a second VS Code terminal in the `backend` directory. On first setup, copy the sample environment file:

```powershell
Copy-Item .env.example .env
```

The sample uses the repository's local PostgreSQL settings and `DB_DDL_AUTO=update` to create development tables from the JPA mappings. For deployment, use managed migrations and set `DB_DDL_AUTO=validate`.

With Maven on `PATH`, compile and test, then start Spring Boot:

```powershell
mvn clean test
mvn spring-boot:run
```

If Maven is not on `PATH`, use its installed command directly:

```powershell
& 'C:\apache-maven-3.10.0\bin\mvn.cmd' clean test
& 'C:\apache-maven-3.10.0\bin\mvn.cmd' spring-boot:run
```

The API listens on `http://localhost:8080`. Open Swagger UI at `http://localhost:8080/swagger-ui.html`.

## Run the Angular client

In a third terminal, go to `frontend`, install dependencies once, and start the dev server:

```powershell
npm install
npm start
```

Then open `http://localhost:4200`. The browser calls the local API at `http://localhost:8080`.
