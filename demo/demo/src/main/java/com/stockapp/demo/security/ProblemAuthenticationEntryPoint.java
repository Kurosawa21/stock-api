package com.stockapp.demo.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.web.AuthenticationEntryPoint;

import java.io.IOException;

/**
 * Point d'entrée des erreurs 401 « non authentifié » (jeton absent, invalide, expiré ou altéré).
 *
 * <p>BUT : répondre en ProblemDetail tout en conservant l'en-tête standard
 * {@code WWW-Authenticate: Bearer ...error="invalid_token"} que les clients OAuth2 savent lire.</p>
 *
 * <p>Pas d'annotation @Component : l'objet est créé avec {@code new} dans SecurityConfig, ce qui évite
 * de casser les tests @WebMvcTest (qui ne chargent pas les composants).</p>
 */
public class ProblemAuthenticationEntryPoint implements AuthenticationEntryPoint {

    /** Composant standard de Spring qui pose l'en-tête WWW-Authenticate (code d'erreur OAuth2 inclus). */
    private final BearerTokenAuthenticationEntryPoint bearer = new BearerTokenAuthenticationEntryPoint();

    /**
     * @param request  requête non authentifiée
     * @param response réponse à remplir (statut 401, en-tête WWW-Authenticate, corps ProblemDetail)
     * @param ex       cause du refus (jeton manquant, signature invalide...)
     * @throws IOException si l'écriture de la réponse échoue
     */
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException ex) throws IOException {
        bearer.commence(request, response, ex); // garde l'en-tête WWW-Authenticate (invalid_token, etc.)
        SecurityProblemWriter.write(request, response, 401, "Non authentifié",
                "Authentification requise, ou jeton invalide ou expiré.");
    }
}
