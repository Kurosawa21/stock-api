package com.stockapp.demo.config;

import com.stockapp.demo.security.KeycloakRealmRoleConverter;
import com.stockapp.demo.security.ProblemAccessDeniedHandler;
import com.stockapp.demo.security.ProblemAuthenticationEntryPoint;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.time.Duration;
import java.util.List;

/**
 * Configuration de la sécurité de l'API stock-api.
 *
 * <p>BUT : transformer l'application en « serveur de ressources » OAuth2 : elle ne gère aucun mot de
 * passe et ne fabrique aucun jeton. Keycloak (le fournisseur d'identité) authentifie les personnes et
 * émet les jetons JWT ; cette classe décide ce que l'API en fait :</p>
 * <ul>
 *   <li>quelles URL sont publiques (documentation, sondes de santé) et lesquelles exigent un jeton ;</li>
 *   <li>quelles URL de supervision (Actuator) sont réservées à l'ADMIN ;</li>
 *   <li>comment les rôles du jeton deviennent des autorités Spring (ADMIN, GESTIONNAIRE) ;</li>
 *   <li>comment les refus 401 / 403 sont renvoyés (format ProblemDetail, RFC 9457) ;</li>
 *   <li>quelles origines de navigateur peuvent appeler l'API (CORS).</li>
 * </ul>
 *
 * <p>Semaine 4 : Spring Boot protège seul les endpoints Actuator, MAIS seulement s'il n'existe aucune
 * SecurityFilterChain personnalisée. Comme nous en définissons une, c'est à nous d'écrire les règles Actuator.</p>
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity // active @PreAuthorize sur les contrôleurs : règles fines par méthode (défense en profondeur)
public class SecurityConfig {

    /**
     * Construit la chaîne de filtres de sécurité appliquée à chaque requête HTTP.
     *
     * @param http constructeur fourni par Spring Security
     * @return la chaîne de filtres configurée
     * @throws Exception exigé par l'API de Spring Security
     */
    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        // Écrivent elles-mêmes un corps ProblemDetail : un refus de filtre n'atteint jamais @RestControllerAdvice.
        AuthenticationEntryPoint entryPoint = new ProblemAuthenticationEntryPoint(); // 401
        AccessDeniedHandler accessDenied = new ProblemAccessDeniedHandler();          // 403

        http
                // CSRF désactivé : l'API est sans état et lit son jeton dans l'en-tête Authorization (aucun cookie d'authentification).
                .csrf(csrf -> csrf.disable())
                // Active CORS : le pré-vol OPTIONS (envoyé sans jeton) est traité AVANT l'autorisation.
                .cors(Customizer.withDefaults())
                // Aucune session HTTP : chaque requête doit porter son jeton.
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Sondes de santé : publiques, car l'orchestrateur (Docker, Kubernetes) les appelle sans jeton.
                        // Les anonymes ne voient AUCUN détail (voir management.endpoint.health.show-details).
                        .requestMatchers("/actuator/health", "/actuator/health/**", "/livez", "/readyz").permitAll()
                        // Tous les autres endpoints Actuator (metrics, prometheus, info...) : réservés à l'ADMIN.
                        // En production, on les place plutôt sur un port de gestion privé (voir NOTE.md).
                        .requestMatchers("/actuator/**").hasRole("ADMIN")
                        // Documentation OpenAPI / Swagger : publique.
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        // Filet de sécurité : tout /api/** exige au moins un rôle connu. Les règles fines sont dans @PreAuthorize.
                        .requestMatchers("/api/**").hasAnyRole("ADMIN", "GESTIONNAIRE")
                        // Refus par défaut : toute autre URL exige au moins d'être authentifié.
                        .anyRequest().authenticated())
                // Erreurs de sécurité détectées par les filtres (jeton absent, rôle manquant).
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDenied))
                // Mode serveur de ressources : lit et valide le jeton "Bearer" ; il faut brancher les deux gestionnaires ici aussi.
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDenied));
        return http.build();
    }

    /**
     * Convertit un jeton Keycloak validé en identité Spring Security.
     * Les rôles de realm (claim realm_access.roles) deviennent des autorités ROLE_ADMIN, ROLE_GESTIONNAIRE...
     *
     * @return le convertisseur utilisé par le serveur de ressources
     */
    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter convertisseur = new JwtAuthenticationConverter();
        convertisseur.setJwtGrantedAuthoritiesConverter(new KeycloakRealmRoleConverter());
        return convertisseur;
    }

    /**
     * Règles CORS : liste précise des origines autorisées à appeler l'API depuis un navigateur.
     * CORS protège l'utilisateur dans son navigateur ; ce n'est PAS un contrôle d'accès côté serveur
     * (curl ou Postman l'ignorent).
     *
     * @param origins origines autorisées, lues dans la propriété app.cors.allowed-origins (défaut : http://localhost:3000)
     * @return la source de configuration CORS appliquée à /api/**
     */
    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins:http://localhost:3000}") List<String> origins) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(origins);                                                          // jamais "*" en pratique
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));                         // en-têtes que le navigateur peut envoyer
        config.setExposedHeaders(List.of("Location", "X-Request-Id"));                              // en-têtes lisibles par le code JavaScript
        config.setAllowCredentials(false);                                                          // le jeton voyage dans l'en-tête, pas dans un cookie
        config.setMaxAge(Duration.ofHours(1));                                                      // durée de mise en cache du pré-vol par le navigateur
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}
