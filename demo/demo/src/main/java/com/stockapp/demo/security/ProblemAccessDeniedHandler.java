package com.stockapp.demo.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;

/**
 * Gestionnaire des erreurs 403 « accès refusé » produites par les filtres de sécurité.
 *
 * <p>BUT : l'utilisateur est bien identifié (jeton valide) mais son rôle ne suffit pas pour l'URL
 * demandée (par exemple un rôle inconnu sur /api/**). La réponse est un ProblemDetail, comme le reste de l'API.</p>
 *
 * <p>Les refus décidés par @PreAuthorize (au niveau méthode) ne passent PAS ici : ils sont traités par le
 * gestionnaire d'AccessDeniedException du GlobalExceptionHandler.</p>
 *
 * <p>Pas d'annotation @Component : créé avec {@code new} dans SecurityConfig.</p>
 */
public class ProblemAccessDeniedHandler implements AccessDeniedHandler {

    /**
     * @param request  requête refusée
     * @param response réponse à remplir (statut 403, corps ProblemDetail)
     * @param ex       cause du refus
     * @throws IOException si l'écriture de la réponse échoue
     */
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException ex) throws IOException {
        // Message volontairement générique : on ne révèle pas quelle règle a refusé l'accès.
        SecurityProblemWriter.write(request, response, 403, "Accès refusé",
                "Vous n'avez pas les droits nécessaires pour cette action.");
    }
}
