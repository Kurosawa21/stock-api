# stock-api

# Stock API

API REST de gestion de stock (produits et catégories), construite avec Spring Boot, Spring Data JPA, PostgreSQL et Flyway.

## Prérequis

- Java 21
- Docker (pour PostgreSQL)

## Lancer la base de données

```bash
docker run --name stock-db -e POSTGRES_DB=stock -e POSTGRES_USER=stock -e POSTGRES_PASSWORD=stock -p 5433:5432 -d postgres:16
```

## Lancer l'application

```bash
./mvnw spring-boot:run
```

(Windows : `mvnw.cmd spring-boot:run`). Au démarrage, Flyway crée les tables et insère des données d'exemple. L'API est disponible sur http://localhost:8081.

## Documentation interactive

Swagger UI : http://localhost:8081/swagger-ui.html

## Endpoints

| Méthode | URL | Description |
|---|---|---|
| GET | `/api/categories` | Liste des catégories |
| GET | `/api/categories/{id}` | Détail d'une catégorie |
| POST | `/api/categories` | Créer une catégorie |
| PUT | `/api/categories/{id}` | Modifier une catégorie |
| DELETE | `/api/categories/{id}` | Supprimer une catégorie |

Exemple : `/api/produits?categorieId=5&prix=10&sort=prix,asc`

## Gestion des erreurs

Toutes les erreurs sont renvoyées au format `ProblemDetail` (RFC 9457) : 400 (validation), 404, 409 (categorie en double, contrainte de base), 500.

## Tests de l'API

Collection Postman dans le dossier `docs/`.

## Architecture

```mermaid
sequenceDiagram
    participant U as User (Postman / front end)
    participant K as Keycloak (identity provider)
    participant A as stock-api (resource server)
    U->>K: Authorization Code + PKCE (login in the browser)
    K-->>U: access token (signed JWT, RS256)
    U->>A: GET /api/produits (Authorization: Bearer ...)
    A->>K: fetch public keys (JWKS), once, then cached
    A-->>U: 200, 401 or 403 (ProblemDetail)
```

Layers: controller (HTTP only) → service (business rules, transactions) → repository (JPA). DTOs and MapStruct mappers keep entities out of the API.

## Security

- Identity is delegated to **Keycloak** (OAuth 2.0 / OpenID Connect). The API stores no password and issues no token.
- Users authenticate with **Authorization Code + PKCE**. The API only **validates** tokens: signature, issuer, expiry and audience.
- Roles (`ADMIN`, `GESTIONNAIRE`) come from the `realm_access.roles` claim. Rules are enforced at two levels: URL (safety net on `/api/**`) and method (`@PreAuthorize`).
- Errors use RFC 9457 `ProblemDetail`, including 401 and 403 produced by the security filters. Internal details are never returned.
- CORS allows only the origins listed in `app.cors.allowed-origins`. CSRF is disabled because the API is stateless and uses no cookie.
- Dependencies are watched by Dependabot. No secret is stored in Git: configuration comes from environment variables.

### Run locally

```powershell
docker compose up -d          # starts Keycloak with the imported realm
.\mvnw spring-boot:run "-Dspring-boot.run.profiles=dev"
```

Demo users (development only): `alice` / `alice-dev-123` (ADMIN), `bob` / `bob-dev-123` (GESTIONNAIRE).

