package com.stockapp.demo.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Écrit à la main une réponse d'erreur au format ProblemDetail (RFC 9457, application/problem+json).
 *
 * <p>BUT : les refus produits par les FILTRES de sécurité (401, 403) surviennent avant le contrôleur ;
 * ils n'atteignent donc jamais le {@code @RestControllerAdvice} qui fabrique les ProblemDetail des autres
 * erreurs. Cette classe utilitaire donne à ces refus le même format JSON que le reste de l'API.</p>
 */
public final class SecurityProblemWriter {

    /** Classe utilitaire : aucune instance. */
    private SecurityProblemWriter() {
    }

    /**
     * Écrit l'erreur dans la réponse HTTP.
     *
     * @param request  requête refusée (son URI devient le champ "instance")
     * @param response réponse à remplir
     * @param status   code HTTP (401 ou 403)
     * @param title    titre court de l'erreur
     * @param detail   explication lisible, sans détail interne sensible
     * @throws IOException si l'écriture dans la réponse échoue
     */
    public static void write(HttpServletRequest request, HttpServletResponse response,
                             int status, String title, String detail) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        // L'URI vient du client : on échappe \ et " pour ne pas casser le JSON ni l'injecter.
        String instance = request.getRequestURI().replace("\\", "\\\\").replace("\"", "\\\"");
        response.getWriter().write("""
                {"type":"about:blank","title":"%s","status":%d,"detail":"%s","instance":"%s"}
                """.formatted(title, status, detail, instance));
    }
}
