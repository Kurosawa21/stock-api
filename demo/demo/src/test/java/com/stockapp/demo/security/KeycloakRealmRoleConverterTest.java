package com.stockapp.demo.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KeycloakRealmRoleConverterTest {

    @Test
    void extrait_les_roles_de_realm() {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "none")
                .claim("realm_access", Map.of("roles", List.of("ADMIN", "offline_access"))).build();

        assertThat(new KeycloakRealmRoleConverter().convert(jwt))
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_ADMIN", "ROLE_offline_access");
    }

    @Test
    void sans_claim_realm_access_aucune_autorite() {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "none").claim("sub", "x").build();

        assertThat(new KeycloakRealmRoleConverter().convert(jwt)).isEmpty();
    }
}