# NOTE.md : carnet d'apprentissage Spring Boot (projet stock-api)

> Dernière mise à jour : fin du lundi de la semaine 4 (observabilité). Prochaine mise à jour : fin du mardi de la semaine 4.
> Règle : ce fichier est mis à jour à la fin de CHAQUE journée. On n'efface jamais une ancienne note : on la corrige ou on la complète.
> Place ce fichier à la racine du projet (à côté de `pom.xml`) et fais-en un commit à chaque mise à jour.

---

## 1. Objectif et plan global (13 semaines)

**Objectif** : devenir développeur backend Java / Spring Boot « cloud-native » avec une couche d'intégration IA, et se faire embaucher à Montréal. Rythme : environ 5 h par jour, 5 jours par semaine. Règle : pratique avant théorie, un seul fil conducteur (le projet de gestion de stock).

| Semaine | Contenu | État |
|---|---|---|
| 1 | Spring Boot : API REST, validation, erreurs, OpenAPI, JPA, Flyway, pagination | fait |
| 2 | Persistance avancée, architecture en couches, MapStruct, tests (JUnit, Mockito, MockMvc, Testcontainers) | fait |
| 3 | Sécurité : Spring Security, JWT local, rôles, CORS, puis Keycloak (OAuth2 / OIDC) | fait |
| 4 | Prêt pour la production : Actuator, Micrometer, logs structurés (lundi fait), RestClient et résilience (mardi), cache, Dockerfile. CV à jour, premières candidatures | en cours |
| 5-6 | Docker en profondeur, Docker Compose, CI/CD (GitHub Actions), bases de Linux | à venir |
| 7-8 | Microservices : découpage en service catalogue et service stock, une base par service, appels résilients, messagerie **Kafka ET RabbitMQ** (quand choisir l'un ou l'autre), traçage distribué | à venir |
| 9 | AWS essentiels (déployer les services) + notions Kubernetes (1 jour) | à venir |
| 10-12 | Spring AI, RAG avec pgvector, MCP, projet 3 | à venir |
| 13 | Portfolio et entrevues simulées | à venir |

---

## 2. Environnement de travail

| Élément | Valeur |
|---|---|
| Java | 21 |
| Spring Boot | 4.1.1 (Spring Framework 7.0.x, Hibernate 7, JUnit 6, Jackson 3) |
| Build | Maven (`.\mvnw`) |
| IDE | IntelliJ IDEA |
| Base de données | PostgreSQL (Docker en dev, Testcontainers dans les tests), migrations Flyway (dossier `src/main/resources/db/migration`) |
| Sécurité | Keycloak 26.8.0 dans Docker (port 8180), realm importé depuis `keycloak/import/` |
| Test d'API | Postman (Authorization Code with PKCE) |
| Système | Windows, PowerShell, Docker Desktop |
| Racine du projet | `D:\Documents\Formations\spring boot\MAJ\stock-api\demo\demo` (le dossier qui contient `pom.xml`) |
| Port de l'API | 8081 |

**Règle de commande PowerShell** : un chemin avec un espace (« spring boot ») se met toujours entre guillemets.
**Nom du realm Keycloak** : à vérifier une fois pour toutes (`stockapp` ou `stock_app`) avec
`curl.exe -s -o NUL -w "%{http_code}" http://localhost:8180/realms/stockapp/.well-known/openid-configuration` (200 = bon nom). Il doit être identique dans le JSON du realm, dans `issuer-uri` et dans les URL de Postman.

---

## 3. Journal par jour

### Semaine 1 : bases de Spring Boot
*(notes tirées du programme ; complète avec tes propres observations)*
- **Lundi** : Spring Initializr, inversion de contrôle (IoC) et injection de dépendances : Spring crée les objets (« beans ») et les fournit par le constructeur. Profils (`application-dev.yaml`, `application-prod.yaml`).
- **Mardi** : contrôleurs REST, DTO (objets d'échange, jamais l'entité), `ResponseEntity`, codes HTTP, Bean Validation (`@Valid`, `@NotBlank`...).
- **Mercredi** : gestion globale des erreurs avec `@RestControllerAdvice` et `ProblemDetail` (RFC 9457) ; documentation OpenAPI avec springdoc.
- **Jeudi** : Spring Data JPA : entités, repositories, requêtes dérivées ; migrations Flyway (on ne modifie JAMAIS une migration déjà appliquée : on en ajoute une nouvelle).
- **Vendredi** : pagination, tri, filtrage ; revue de la semaine.

### Semaine 2 : persistance, architecture, tests
- **Lundi** : relations JPA (`@OneToMany`, `@ManyToOne`), problème N+1 (une requête par ligne enfant), `@Transactional`.
- **Mardi** : architecture en couches : controller (HTTP seulement) puis service (règles métier, transactions) puis repository (accès aux données). MapStruct génère les conversions entité vers DTO à la compilation.
- **Mercredi** : tests unitaires JUnit 5 et Mockito sur la couche service.
- **Jeudi** : `@WebMvcTest` (tranche web, service simulé) et `@DataJpaTest` (tranche persistance).
- **Vendredi** : Testcontainers : tests d'intégration avec un vrai PostgreSQL dans Docker.

### Semaine 3 : sécurité

#### Lundi : fondations de Spring Security
- Toute requête traverse une **chaîne de filtres** (`SecurityFilterChain`) avant d'atteindre le contrôleur.
- **Authentification** = « qui es-tu ? » (réponse 401 si inconnu). **Autorisation** = « as-tu le droit ? » (réponse 403 si identifié mais refusé).
- Mots de passe : jamais en clair. **BCrypt** : hachage lent, salé, non réversible ; limite de 72 caractères.
- `hasRole('ADMIN')` teste l'autorité `ROLE_ADMIN` (le préfixe `ROLE_` s'ajoute à la main quand on convertit soi-même).

#### Mardi : utilisateur/mot de passe puis JWT local
- Un **JWT** = trois parties (en-tête, contenu, signature) ; le contenu est lisible par tous, seule la signature le protège.
- Version « locale » : l'API fabriquait ses jetons (secret partagé HS256) et avait un `/api/auth/login`. Excellent pour apprendre, mais abandonné jeudi.
- Piège : `JwtProperties.secret() is null` : la propriété `app.security.jwt.secret` manquait dans `application-dev.yaml`.

#### Mercredi : rôles, refus propres, CORS, comptes
- **Deux niveaux d'autorisation** : URL (filet large dans `SecurityConfig`) et méthode (`@PreAuthorize`, règles fines). Une annotation sur la méthode REMPLACE celle de la classe.
- `@PreAuthorize` fonctionne par **proxy** : une méthode privée, un appel interne à la même classe ou une classe `final` échappent à la règle, sans erreur.
- **D'où viennent les 401/403** : un refus de filtre n'atteint jamais le `@RestControllerAdvice` (corps vide par défaut) : on écrit nous-mêmes `ProblemAuthenticationEntryPoint` (401) et `ProblemAccessDeniedHandler` (403). Un refus de `@PreAuthorize` lance `AccessDeniedException` depuis le contrôleur : sans gestionnaire dédié, il devenait un **500** au lieu d'un 403.
- **CORS** : protection du navigateur (pré-vol `OPTIONS` sans jeton), liste précise d'origines, jamais `*`. Ce n'est PAS un contrôle d'accès serveur (curl l'ignore).
- **CSRF** : on le désactive quand il n'y a pas de cookie d'authentification (API sans état avec jeton dans l'en-tête).
- Comptes : première création d'un administrateur par variables d'environnement ; mot de passe jamais dans les logs (masquer `toString()` des records).

#### Jeudi : Keycloak, OAuth2 / OIDC, serveur de ressources
- **Pourquoi déléguer l'identité** : un seul endroit pour comptes, SSO, MFA, rotation des clés, révocation. Avec plusieurs microservices : un seul fournisseur d'identité au lieu de plusieurs bases d'utilisateurs.
- Équivalences Azure AD vers Keycloak : tenant = realm, app registration = client, app roles = realm roles.
- **OAuth2** = autorisation (jeton d'accès). **OIDC** = authentification (ajoute le jeton d'identité, destiné au client ; l'API ne reçoit que le jeton d'accès).
- **Flux** : Authorization Code + PKCE (standard actuel) ; Client Credentials (service à service) ; Password (déprécié, retiré d'OAuth 2.1) ; Implicit (abandonné).
- **`issuer-uri`** : Spring lit `/.well-known/openid-configuration`, récupère les clés publiques (JWKS), vérifie signature (RS256), émetteur (`iss`) et expiration, à la PREMIÈRE requête avec jeton. L'API démarre même si Keycloak est éteint.
- **Docker Compose** : fichier `docker-compose.yml` à la racine du projet ; image avec version FIXE (jamais `latest`) ; `start-dev --import-realm` ; port `8180:8080` ; volume `./keycloak/import`.
- **Realm** : rôles `ADMIN` et `GESTIONNAIRE` ; utilisateurs `alice` (ADMIN) et `bob` (GESTIONNAIRE) ; client public `stockapp-api-client`, flux Authorization Code, PKCE `S256`.
- L'export « Partial export » de Keycloak **n'inclut pas les utilisateurs** : on les ajoute à la main dans le JSON (bloc `users`), avec email, prénom, nom et mot de passe non temporaire.
- `KeycloakRealmRoleConverter` : lit `realm_access.roles` et ajoute `ROLE_`.
- **Postman** : OAuth 2.0, Authorization Code (With PKCE), « Authorize using browser » coché, Callback `https://oauth.pstmn.io/v1/callback` (à ajouter dans les Valid redirect URIs du client), Client Authentication « Send client credentials in body », Scope `openid`.
- **Nettoyage** : suppression de `AuthController`, `AuthService`, `JwtService`, `AppUser`, comptes, `AdminBootstrapRunner`... ; migration Flyway `V8__drop_app_user.sql` (`DROP TABLE IF EXISTS app_user;`).
- **Tests sans Keycloak** : `@MockitoBean JwtDecoder` + post-processeur `jwt().authorities(...)` (`jetonAvecRole("ADMIN")` dans `IntegrationTestBase`).

#### Vendredi : consolidation sécurité et livraison
- **Audience (`aud`)** : vérifier pour QUELLE API le jeton a été émis (sinon un jeton d'une autre API du même realm serait accepté). Keycloak : mapper « Audience » sur le client, `included.custom.audience = stockapp-api` ; Spring : propriété `spring.security.oauth2.resourceserver.jwt.audiences: stockapp-api`. Il faut aussi l'ajouter au JSON d'import pour que `docker compose down` puis `up` ne l'efface pas.
- **OWASP Top 10** relié à nos contrôles (accès, cryptographie, injection, mauvaise configuration, composants vulnérables, fuites dans les erreurs).
- **Tests de sécurité** : en-têtes de sécurité (`nosniff`, `no-store`) ; une erreur interne ne révèle jamais son message ni la pile d'appels.
- **Chaîne d'approvisionnement** : Dependabot (`.github/dependabot.yml`), secret scanning et push protection sur GitHub, recherche de secrets avec `git grep`, `.gitignore` complété.
- **Couverture de tests** : JaCoCo (rapport dans `target\site\jacoco\index.html`) ; viser environ 80 % sur la logique métier, pas 100 % à tout prix.
- **Documentation de portfolio** : README en anglais (diagramme Mermaid, section Security), ADR `docs/adr/0001-delegate-identity-to-keycloak.md`, tag Git `v0.3.0`.
- **Simulation d'entrevue** : 12 questions (voir section 7).
- **Commentaires dans le code** : chaque classe a un en-tête qui explique son but ; chaque champ et méthode a un commentaire sur son rôle.

### Semaine 4 : prêt pour la production

#### Lundi : observabilité (Actuator, Micrometer, logs structurés)
- **Observabilité** = comprendre ce qui se passe en production grâce aux **logs** (ce qui s'est passé), aux **métriques** (nombres dans le temps) et aux **traces** (une requête à travers plusieurs services, vu en semaine 7).
- **Actuator** (`spring-boot-starter-actuator`) expose des URL de supervision sous `/actuator`. On choisit ce qu'on expose par une liste blanche : `management.endpoints.web.exposure.include: health,info,metrics,prometheus`. On n'expose JAMAIS `env`, `beans` ni `heapdump` (secrets et détails internes).
- **Sondes** : *liveness* = « le processus est-il vivant ? » (échec : l'orchestrateur redémarre) ; *readiness* = « peut-il recevoir du trafic ? » (échec : on cesse de lui envoyer du trafic, sans redémarrer). Ne jamais mettre une dépendance externe fragile dans la liveness. Activation : `management.endpoint.health.probes.enabled: true` (+ `add-additional-paths: true` pour `/livez` et `/readyz`).
- **Santé détaillée** : `show-details: when-authorized` + `roles: ADMIN` : un anonyme voit seulement `UP`/`DOWN`, l'ADMIN voit les composants (base de données, disque).
- **Piège de sécurité** : Spring Boot ne protège Actuator tout seul que s'il n'existe AUCUNE `SecurityFilterChain` personnalisée. Comme nous en avons une, il faut écrire les règles : sondes de santé publiques, tout le reste de `/actuator/**` réservé à l'ADMIN (sinon `/actuator/health` répond 401).
- **Micrometer** = SLF4J des métriques : le code mesure une fois, le registre (ici Prometheus, dépendance `micrometer-registry-prometheus`) décide du format. Lecture : `/actuator/prometheus`. Étiquette commune : `management.metrics.tags.application`.
- **Métrique métier** : `StockMetrics` (deux compteurs `stock.transferts`, étiquette `resultat` = `succes` ou `echec`), visibles comme `stock_transferts_total`. Penser à ajouter `@Mock StockMetrics` dans le test unitaire du service (sinon `NullPointerException`).
- **Logs structurés** : `logging.structured.format.console: ecs` (autres formats : `logstash`, `gelf`). En production on veut du JSON (une ligne = un objet filtrable par champ), en développement du texte lisible.
- **Liaison souple (relaxed binding)** : une variable d'environnement correspond à une propriété : points en soulignés, tirets supprimés, majuscules. `logging.structured.format.console` devient `LOGGING_STRUCTURED_FORMAT_CONSOLE`. Spring Boot la lit une seule fois, au tout début du démarrage, pour configurer le système de logs. Priorité : la variable d'environnement l'emporte sur `application.yaml`. C'est le principe de la configuration externalisée (on change le comportement sans toucher au code).
- **Identifiant de requête** : `CorrelationIdFilter` lit `X-Request-Id` (ou génère un UUID), le met dans le **MDC** (clé `requestId`, recopiée dans chaque ligne de log JSON), le renvoie dans la réponse, puis nettoie le MDC (les threads sont réutilisés). Un identifiant fourni n'est accepté que s'il ne contient que lettres, chiffres et tirets : sinon risque de **log injection** (retours à la ligne pour falsifier les logs).
- **Tests** (`ObservabilityIntegrationTest`) : santé publique sans détail, sondes, détails réservés à l'ADMIN, `/actuator/prometheus` (401 / 403 / 200), métrique métier, `/actuator/env` introuvable, identifiant généré / conservé / remplacé.
- **Git** : `git status` avant `git add -A` ; `target/`, `.idea/` et les secrets vont dans `.gitignore`.

#### Mardi : RestClient et résilience (à venir)

---

## 4. Glossaire

| Mot | Définition |
|---|---|
| Bean | Objet créé et géré par Spring (injectable dans les autres classes) |
| DTO | Objet d'échange avec le client ; on n'expose jamais l'entité |
| Entité | Classe liée à une table de la base (JPA) |
| Migration | Script SQL versionné (Flyway) qui fait évoluer le schéma |
| Proxy | Objet intermédiaire créé par Spring pour ajouter un comportement (`@Transactional`, `@PreAuthorize`) |
| JWT | Jeton signé : en-tête, contenu (claims), signature |
| Claim | Information dans le jeton (`iss`, `sub`, `exp`, `aud`, `realm_access`...) |
| Realm | Espace Keycloak isolé (utilisateurs, rôles, clients) |
| Client (OAuth2) | Application qui demande un jeton (ici Postman) |
| PKCE | Preuve qui lie le code d'autorisation au client qui l'a demandé |
| JWKS | Liste des clés publiques servant à vérifier la signature |
| Image / conteneur | Modèle Docker / instance en marche de ce modèle |
| Racine du projet | Dossier qui contient `pom.xml` |
| Racine Git | Dossier qui contient `.git` (peut différer de la racine du projet) |
| MDC | Dictionnaire de SLF4J lié au thread courant ; ses valeurs sont recopiées dans chaque ligne de log |
| Actuator | Bibliothèque Spring Boot qui expose des URL de supervision (`/actuator/...`) |
| Liveness / readiness | Sondes : vivant (sinon redémarrage) / prêt à recevoir du trafic (sinon on cesse d'envoyer du trafic) |
| Micrometer | Façade de métriques (comme SLF4J pour les logs) ; Prometheus est un registre / collecteur |
| Log injection | Falsification des logs par des retours à la ligne glissés dans une valeur fournie par un client |
| Relaxed binding | Correspondance souple entre variable d'environnement et propriété (`A_B_C` = `a.b.c`) |

---

## 5. Commandes utiles (PowerShell, depuis la racine du projet)

```powershell
cd "D:\Documents\Formations\spring boot\MAJ\stock-api\demo\demo"

.\mvnw clean compile                       # compile (premier test si IntelliJ affiche des erreurs étranges)
.\mvnw clean test                          # tous les tests (Docker doit tourner : Testcontainers)
.\mvnw clean verify                        # tests + rapport JaCoCo
.\mvnw test -Dtest="NomDeClasseTest"       # un seul test

docker compose up -d                       # démarre Keycloak en arrière-plan
docker compose ps                          # état des conteneurs
docker compose logs --tail 60 keycloak     # dernières lignes de log
docker compose logs -f keycloak            # suivre en direct (Ctrl+C pour quitter, le conteneur continue)
docker compose down                        # arrête ET supprime les conteneurs

git status ; git branch                    # état et branche
git switch -c feature/nom                  # nouvelle branche
git add -A ; git commit -m "feat: ..."     # enregistrer
git switch main ; git merge feature/nom    # fusionner
```

---

## 6. Pièges rencontrés et remèdes

| Symptôme | Cause | Remède |
|---|---|---|
| `required a bean of type 'AuthService'` | Une classe de l'ancienne authentification traîne | Supprimer `AuthController` et ses voisins, puis `clean test` |
| 403 sur un POST dans un `@WebMvcTest` | La tranche web ne charge pas `SecurityConfig` : CSRF actif par défaut | `@Import(SecurityConfig.class)` + `@MockitoBean JwtDecoder` |
| `Unknown property "id" in result type` (MapStruct) | IntelliJ lance MapStruct avant Lombok | `.\mvnw clean compile` ; si Maven réussit : activer l'annotation processing dans IntelliJ, Rebuild Project ; sinon ordre des processeurs dans `pom.xml` (Lombok, lombok-mapstruct-binding, MapStruct) |
| `mkdir /run/desktop/mnt/host/d: file exists` | Docker Desktop perd le montage du disque D: | Quitter Docker Desktop, `wsl --shutdown`, relancer |
| Firefox : « connection was reset » sur le port 8180 | Keycloak démarre encore (30 à 90 s) | Attendre la ligne `started in` dans les logs |
| « Restart login cookie not found » | Le navigateur intégré de Postman perd les cookies | Cocher « Authorize using browser » et ajouter le callback `https://oauth.pstmn.io/v1/callback` |
| `invalid_client` à l'échange du jeton | Client public avec un secret vide en Basic | « Send client credentials in body » |
| 401 sur tous les appels | `iss` du jeton différent de `issuer-uri` (nom du realm, port, `localhost` vs `127.0.0.1`) | Comparer avec le contenu du jeton (jwt.io, en développement seulement) |
| 403 alors que le rôle existe | Rôle de client au lieu de rôle de realm, ou convertisseur non branché | Vérifier `realm_access.roles` et `jwtAuthenticationConverter` |
| 500 au lieu de 403 sur une suppression | Pas de gestionnaire `AccessDeniedException` | Ajouter le gestionnaire dans `GlobalExceptionHandler` |
| YAML invalide | Deux clés `app:` identiques, ou tabulation | Fusionner les blocs, 2 espaces d'indentation |
| Realm vide après redémarrage | JSON absent de `keycloak/import` ou invalide | Vérifier le fichier et la commande `--import-realm` |
| 401 sur `/actuator/health` | Pas de règle Actuator dans la `SecurityFilterChain` personnalisée | `permitAll` pour les sondes de santé, `hasRole('ADMIN')` pour le reste, AVANT `anyRequest()` |
| 404 sur `/actuator/prometheus` | Dépendance Prometheus manquante, ou `prometheus` absent de `include` | Ajouter la dépendance et la liste blanche |
| 404 sur `/livez` | `add-additional-paths: true` manquant | L'ajouter sous `management.endpoint.health.probes` |
| `NullPointerException` dans le test du service après ajout de `StockMetrics` | Mockito injecte `null` | Ajouter `@Mock private StockMetrics metrics;` |

---

## 7. Questions d'entrevue (réponses modèles, en anglais)

1. **OAuth 2.0 vs OpenID Connect ?** OAuth 2.0 delegates *access* (access token: "this app may call this API"). OIDC adds *identity* on top (ID token: "who the user is").
2. **Why Authorization Code with PKCE and not the Password grant?** The app never sees the user's password; PKCE binds the code to the client that asked for it, so a stolen code is useless. The Password grant is deprecated and removed from OAuth 2.1.
3. **What does `issuer-uri` do?** Spring reads the discovery document, fetches the public keys (JWKS), and validates signature, issuer and expiry. Keys can rotate without redeploying; it happens on the first request with a token.
4. **Authentication vs authorization, 401 vs 403?** Authentication = who are you; authorization = what may you do. 401 = unknown or invalid identity; 403 = known identity, not allowed.
5. **URL or method security?** Both: URL rules are a broad safety net, method rules (`@PreAuthorize`) are fine-grained. A method annotation overrides the class one.
6. **Why is CSRF disabled? When to keep it?** No authentication cookie (stateless, token in the header), so the browser cannot be tricked into sending credentials. Keep it with sessions and cookies.
7. **What is CORS? Is it server security?** A browser policy: preflight `OPTIONS`, allowed origins. It does not protect against curl or other servers.
8. **Why validate `aud`?** To reject tokens issued for another API of the same realm.
9. **How do Keycloak roles reach Spring Security?** A converter reads `realm_access.roles` and creates `ROLE_<name>` authorities, so `hasRole` works.
10. **A JWT cannot be revoked: what do you do?** Short lifetime, refresh tokens, and introspection or a deny-list when immediate revocation is required.
11. **How do you test secured endpoints without Keycloak?** `@WithMockUser`, the `jwt()` request post-processor, and a mocked `JwtDecoder`.
12. **How do two microservices call each other securely?** Client Credentials with a service account (or token propagation), TLS, and one audience per service.

---

## 7 bis. Décisions de plan

- **RabbitMQ ajouté** (semaine 8) : demandé par William car vu dans une offre d'emploi. Contenu prévu : concepts AMQP (producteur, exchange, binding, queue, consommateur, acquittement), types d'exchange (direct, topic, fanout), files d'erreurs (dead-letter), nouvelle tentative, Spring AMQP, RabbitMQ dans Docker Compose (image avec interface de gestion), tests avec Testcontainers, et tableau de choix Kafka contre RabbitMQ.
- Kafka est conservé mais ramené à l'essentiel (producteur, consommateur, groupes, partitions, idempotence, pattern Outbox) ; Kubernetes passe en notions (1 jour, semaine 9).
- **À revérifier au début de la semaine 8** : le nom du starter Spring Boot pour RabbitMQ. La documentation de Boot 4.1 cite `spring-boot-starter-amqp` ; les versions plus récentes de la documentation distinguent `spring-boot-starter-rabbitmq` (AMQP 0.9.1, le plus répandu), `spring-boot-starter-amqp` (AMQP 1.0 générique) et `spring-boot-starter-amqp-rabbitmq` (AMQP 1.0 propre à RabbitMQ). Spring AMQP 4.2.0 est sorti le 19 novembre 2026.

---

## 8. Prochaines étapes

- Semaine 4, lundi : Actuator, Micrometer, logs structurés (voir le programme du jour).
- Semaine 4, mardi à vendredi : RestClient, résilience (`@Retryable` de Spring 7, circuit breaker), cache, Dockerfile ; mise à jour du CV et premières candidatures.
