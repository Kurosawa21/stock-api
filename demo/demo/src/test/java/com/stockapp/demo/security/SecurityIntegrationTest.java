package com.stockapp.demo.security;

import com.jayway.jsonpath.JsonPath;
import com.stockapp.demo.IntegrationTestBase;
import com.stockapp.demo.config.JwtProperties;
import com.stockapp.demo.model.Role;
import com.stockapp.demo.security.JwtService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtEncoder;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SecurityIntegrationTest extends IntegrationTestBase {

    @Autowired private JwtEncoder jwtEncoder;
    @Autowired private JwtProperties jwtProperties;

    // ---------- outils ----------

    /*private String login(String username, String motDePasse) throws Exception {
        String corps = """
                {"username": "%s", "password": "%s"}
                """.formatted(username, motDePasse);
        String json = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.accessToken");
    }*/

    private static String bearer(String jeton) {
        return "Bearer " + jeton;
    }

    private static String base64Url(String texte) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(texte.getBytes(StandardCharsets.UTF_8));
    }

    // ---------- login ----------

    @Test
    @DisplayName("login : bons identifiants, jeton de type Bearer valable 1800 secondes")
    void login_ok() throws Exception {

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"admin\", \"password\": \"admin123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").exists())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(1800));
    }

    @Test
    @DisplayName("login : mauvais mot de passe et utilisateur inconnu donnent la même réponse 401")
    void login_refuse_sans_enumeration() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"admin\", \"password\": \"faux\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Identifiants invalides"));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"inconnu\", \"password\": \"faux\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Identifiants invalides"));
    }

    // ---------- accès avec jeton ----------

    @Test
    @DisplayName("sans jeton : 401 avec WWW-Authenticate: Bearer")
    void sans_jeton() throws Exception {
        mvc.perform(get("/api/produits"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", startsWith("Bearer")));
    }

    @Test
    @DisplayName("jeton valide : 200")
    void jeton_valide() throws Exception {
        mvc.perform(get("/api/produits").header("Authorization", bearer(tokenPour(Role.ADMIN))))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("jeton fantaisiste : 401")
    void jeton_fantaisiste() throws Exception {
        mvc.perform(get("/api/produits").header("Authorization", bearer("n.importe.quoi")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("l'ancien HTTP Basic n'est plus accepté")
    void basic_refuse() throws Exception {
        mvc.perform(get("/api/produits").with(httpBasic("admin", "admin123")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("jeton expiré : 401 avec invalid_token")
    void jeton_expire() throws Exception {
        Clock passe = Clock.fixed(Instant.now().minus(2, ChronoUnit.HOURS), ZoneOffset.UTC);
        Authentication admin = UsernamePasswordAuthenticationToken.authenticated(
                "admin", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        String expire = new JwtService(jwtEncoder, jwtProperties, passe).emettre(admin).accessToken();

        mvc.perform(get("/api/produits").header("Authorization", bearer(expire)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(header().string("WWW-Authenticate", containsString("invalid_token")));
    }

    @Test
    @DisplayName("jeton non signé (alg none) déclarant ADMIN : 401")
    void alg_none_refuse() throws Exception {
        String entete = base64Url("{\"alg\":\"none\",\"typ\":\"JWT\"}");
        String payload = base64Url("{\"sub\":\"admin\",\"roles\":[\"ADMIN\"],\"iss\":\"%s\",\"exp\":%d}"
                .formatted(jwtProperties.issuer(), Instant.now().plusSeconds(600).getEpochSecond()));

        mvc.perform(get("/api/produits").header("Authorization", bearer(entete + "." + payload + ".")))
                .andExpect(status().isUnauthorized());
    }

    // ---------- rôles ----------

    @Test
    @DisplayName("DELETE par un gestionnaire : 403")
    void delete_gestionnaire() throws Exception {
        mvc.perform(delete("/api/produits/999999")
                        .header("Authorization", bearer(tokenPour(Role.GESTIONNAIRE))))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("DELETE par un administrateur : autorisé, la requête atteint le service (404)")
    void delete_admin() throws Exception {
        mvc.perform(delete("/api/produits/999999")
                        .header("Authorization", bearer(tokenPour(Role.ADMIN))))
                .andExpect(status().isNotFound());
    }

    // ---------- identité ----------

    @Test
    @DisplayName("/api/auth/me : renvoie l'identité et les rôles lus dans le jeton")
    void me() throws Exception {
        mvc.perform(get("/api/auth/me").header("Authorization", bearer(tokenPour(Role.GESTIONNAIRE))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("gestionnaire"))
                .andExpect(jsonPath("$.roles[0]").value("GESTIONNAIRE"));
    }

    @Test
    @DisplayName("documentation publique")
    void documentation_publique() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("sans jeton : le 401 est un ProblemDetail, pas un corps vide")
    void sans_jeton_corps_problemdetail() throws Exception {
        mvc.perform(get("/api/produits"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(header().string("WWW-Authenticate", startsWith("Bearer")));
    }

    @Test
    @DisplayName("gestionnaire : suppression refusée en 403 ProblemDetail (et non 500)")
    void gestionnaire_suppression_403() throws Exception {
        mvc.perform(delete("/api/produits/999999")
                        .header("Authorization", bearer(tokenPour(Role.GESTIONNAIRE))))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @DisplayName("CORS : le pré-vol d'une origine autorisée est accepté sans jeton")
    void cors_origine_autorisee() throws Exception {
        mvc.perform(options("/api/produits")
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"));
    }

    @Test
    @DisplayName("CORS : une origine inconnue est refusée")
    void cors_origine_refusee() throws Exception {
        mvc.perform(options("/api/produits")
                        .header("Origin", "http://site-inconnu.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }
}