package com.stockapp.demo.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.stockapp.demo.config.JwtProperties;
import com.stockapp.demo.dto.response.TokenResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-with-at-least-32-bytes!!";
    private static final String ISSUER = "https://stock-api.local";

    private final JwtProperties properties = new JwtProperties(SECRET, ISSUER, Duration.ofMinutes(30));
    private final SecretKey cle = cle(SECRET);
    private final JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(cle));
    private final NimbusJwtDecoder decoder = decodeur(cle);

    private static SecretKey cle(String secret) {
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    private static NimbusJwtDecoder decodeur(SecretKey cle) {
        NimbusJwtDecoder d = NimbusJwtDecoder.withSecretKey(cle).macAlgorithm(MacAlgorithm.HS256).build();
        d.setJwtValidator(JwtValidators.createDefaultWithIssuer(ISSUER));
        return d;
    }

    private static Authentication utilisateur(String nom, String role) {
        return UsernamePasswordAuthenticationToken.authenticated(
                nom, null, List.of(new SimpleGrantedAuthority("ROLE_" + role)));
    }

    private String jeton(String nom, String role) {
        return new JwtService(encoder, properties, Clock.systemUTC()).emettre(utilisateur(nom, role)).accessToken();
    }

    @Test
    @DisplayName("le jeton émis contient le sujet, l'émetteur, les rôles et une expiration à 30 minutes")
    void jeton_valide() {
        TokenResponse reponse = new JwtService(encoder, properties, Clock.systemUTC())
                .emettre(utilisateur("admin", "ADMIN"));

        Jwt jwt = decoder.decode(reponse.accessToken());

        assertThat(reponse.tokenType()).isEqualTo("Bearer");
        assertThat(reponse.expiresIn()).isEqualTo(1800);
        assertThat(jwt.getSubject()).isEqualTo("admin");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo(ISSUER);
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("ADMIN");
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofMinutes(30));
    }

    @Test
    @DisplayName("un jeton expiré depuis 2 heures est refusé")
    void jeton_expire() {
        Clock passe = Clock.fixed(Instant.now().minus(2, ChronoUnit.HOURS), ZoneOffset.UTC);
        String expire = new JwtService(encoder, properties, passe).emettre(utilisateur("admin", "ADMIN")).accessToken();

        assertThatThrownBy(() -> decoder.decode(expire)).isInstanceOf(BadJwtException.class);
    }

    @Test
    @DisplayName("une signature altérée est refusée")
    void signature_alteree() {
        String[] parties = jeton("admin", "ADMIN").split("\\.");
        char premier = parties[2].charAt(0);
        char autre = premier == 'A' ? 'B' : 'A';
        String altere = parties[0] + "." + parties[1] + "." + autre + parties[2].substring(1);

        assertThatThrownBy(() -> decoder.decode(altere)).isInstanceOf(BadJwtException.class);
    }

    @Test
    @DisplayName("élévation de privilège : modifier le rôle dans le payload sans re-signer est refusé")
    void payload_falsifie() {
        String[] parties = jeton("gestionnaire", "GESTIONNAIRE").split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(parties[1]), StandardCharsets.UTF_8);
        String falsifie = payload.replace("GESTIONNAIRE", "ADMIN");
        String partieFalsifiee = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(falsifie.getBytes(StandardCharsets.UTF_8));

        String token = parties[0] + "." + partieFalsifiee + "." + parties[2];

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(BadJwtException.class);
    }

    @Test
    @DisplayName("un jeton signé avec un autre secret est refusé")
    void autre_secret() {
        SecretKey autreCle = cle("another-secret-which-is-also-32-bytes-long!!");
        JwtEncoder autreEncodeur = new NimbusJwtEncoder(new ImmutableSecret<>(autreCle));
        String etranger = new JwtService(autreEncodeur, properties, Clock.systemUTC())
                .emettre(utilisateur("admin", "ADMIN")).accessToken();

        assertThatThrownBy(() -> decoder.decode(etranger)).isInstanceOf(BadJwtException.class);
    }
}