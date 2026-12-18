# 1. Delegate identity to Keycloak

Date: 2026-12-11
Status: Accepted

## Context
The first version of stock-api issued its own JWTs (HS256), stored users and BCrypt hashes in PostgreSQL, and exposed a login endpoint.
This makes the API responsible for passwords, account lifecycle and token signing, and each future microservice would need the same code.

## Decision
Use Keycloak as the identity provider (Authorization Code + PKCE). The API becomes an OAuth 2.0 resource server: it validates tokens (issuer, audience, signature through JWKS) and maps `realm_access.roles` to Spring authorities.

## Consequences
+ No passwords or user tables in the API; MFA, SSO and password policies come with the provider.
+ Every future service can validate the same tokens without sharing a secret.
+ The previous local-auth implementation is kept in Git history (tag `v0.3-local-auth`).
- A new infrastructure component to run, upgrade and secure.
- The API depends on Keycloak for the public keys (cached after the first request).