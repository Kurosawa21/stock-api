package com.stockapp.demo.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Traduit les rôles de realm Keycloak en autorités Spring Security.
 *
 * <p>BUT : Keycloak range les rôles dans la claim {@code realm_access.roles}, alors que Spring Security
 * cherche par défaut une claim {@code scope}. Sans ce convertisseur, {@code hasRole('ADMIN')} et
 * {@code @PreAuthorize} ne verraient aucun rôle et refuseraient tout (403).</p>
 *
 * <p>Exemple : {@code {"realm_access":{"roles":["ADMIN"]}}} donne l'autorité {@code ROLE_ADMIN}.</p>
 */
public class KeycloakRealmRoleConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

    /**
     * @param jwt jeton déjà validé (signature, émetteur, expiration)
     * @return une autorité {@code ROLE_<nom>} par rôle de realm ; liste vide si la claim est absente ou mal formée
     */
    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        // La claim est un objet JSON : { "roles": [ ... ] }. On vérifie chaque niveau avant de l'utiliser.
        Object realmAccess = jwt.getClaim("realm_access");
        if (!(realmAccess instanceof Map<?, ?> map) || !(map.get("roles") instanceof Collection<?> roles)) {
            return List.of(); // pas de rôle : l'utilisateur sera authentifié mais refusé par les règles d'accès
        }
        return roles.stream()
                // Le préfixe ROLE_ est obligatoire : hasRole('ADMIN') teste l'autorité "ROLE_ADMIN".
                .map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r))
                .toList();
    }
}
