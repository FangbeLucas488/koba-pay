# Koba-Pay Bloc 1

Ce dépôt contient actuellement la base du backend Java 21 / Spring Boot pour un monolithe modulaire, ainsi que le frontend Angular existant et le service de développement PostgreSQL.

## Base backend

La base backend configure PostgreSQL, JPA, les paramètres basés sur l'environnement, CORS, OpenAPI et la gestion partagée des Problem Detail. Les packages utilisateur, portefeuille et transaction sont des scaffolds ; leurs entités, points d'entrée et règles métier ne sont pas implémentés dans cette étape.

## Exécuter le backend localement

Démarrez PostgreSQL depuis la racine du dépôt :

~~~powershell
docker compose up -d postgres
~~~

Optionnellement, copiez backend/.env.example vers backend/.env pour remplacer les paramètres locaux du backend. Spring Boot lit ce fichier lorsqu'il est lancé depuis le répertoire backend ; les variables d'environnement du système d'exploitation ont la priorité.

Compilez et exécutez le backend depuis le répertoire backend :

~~~powershell
mvn clean compile
mvn spring-boot:run
~~~

Le document OpenAPI est disponible à l'adresse http://localhost:8080/v3/api-docs, et Swagger UI est disponible à l'adresse http://localhost:8080/swagger-ui.html. L'API n'a pas encore de routes de fonctionnalités, de sorte que les flux de travail existants du frontend deviennent utilisables lors des étapes d'implémentation ultérieures.
