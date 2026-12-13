package com.stockapp.demo.config;

import com.stockapp.demo.security.KeycloakRealmRoleConverter;
import com.stockapp.demo.security.ProblemAccessDeniedHandler;
import com.stockapp.demo.security.ProblemAuthenticationEntryPoint;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.time.Duration;
import java.util.List;
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        AuthenticationEntryPoint problemEntryPoint = new ProblemAuthenticationEntryPoint();      // NOUVEAU
        AccessDeniedHandler problemAccessDenied = new ProblemAccessDeniedHandler();               // NOUVEAU

        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        // NOUVEAU : filet de sécurité, les règles fines sont dans les @PreAuthorize
                        .requestMatchers("/api/**").hasAnyRole("ADMIN", "GESTIONNAIRE")
                        .anyRequest().authenticated())
                .exceptionHandling(ex -> ex            // NOUVEAU
                        .authenticationEntryPoint(problemEntryPoint)
                        .accessDeniedHandler(problemAccessDenied))
                // lit "Authorization: Bearer ...", valide le jeton avec le bean JwtDecoder
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        .authenticationEntryPoint(problemEntryPoint)            // NOUVEAU
                        .accessDeniedHandler(problemAccessDenied));          // NOUVEAU;
        return http.build();
    }

    // Transforme le claim "roles": ["ADMIN"] en autorité ROLE_ADMIN (pour que hasRole("ADMIN") fonctionne)
    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        //for standard jwt
//        JwtGrantedAuthoritiesConverter autorites = new JwtGrantedAuthoritiesConverter();
//        autorites.setAuthoritiesClaimName("roles");
//        autorites.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter convertisseur = new JwtAuthenticationConverter();
//        convertisseur.setJwtGrantedAuthoritiesConverter(autorites);
        //for Keycloak SSO jwt
        convertisseur.setJwtGrantedAuthoritiesConverter(new KeycloakRealmRoleConverter());
        return convertisseur;
    }


//    @Bean
//    PasswordEncoder passwordEncoder() {
//        return new BCryptPasswordEncoder();
//    }

    // NOUVEAU (exercice 3) : CORS
    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins:http://localhost:3000}") List<String> origins) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(origins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setExposedHeaders(List.of("Location"));
        config.setAllowCredentials(false);                 // le jeton voyage dans l'en-tête, pas dans un cookie
        config.setMaxAge(Duration.ofHours(1));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}