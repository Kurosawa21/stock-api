package com.stockapp.demo.observability;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Donne à chaque requête HTTP un identifiant unique (« identifiant de corrélation »).
 *
 * <p>BUT : retrouver, dans les logs, toutes les lignes écrites pendant UNE requête. L'identifiant est :</p>
 * <ul>
 *   <li>repris de l'en-tête {@code X-Request-Id} si le client en envoie un valide (utile derrière une passerelle) ;</li>
 *   <li>sinon généré (UUID) ;</li>
 *   <li>placé dans le MDC de SLF4J (clé {@code requestId}), que les logs JSON structurés recopient automatiquement ;</li>
 *   <li>renvoyé dans l'en-tête de la réponse, pour que le client puisse le citer lors d'un signalement de bogue.</li>
 * </ul>
 *
 * <p>Ordre HIGHEST_PRECEDENCE : le filtre passe AVANT la chaîne de sécurité, donc même les réponses 401 et 403
 * portent un identifiant.</p>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

    /** Nom de l'en-tête HTTP lu à l'entrée et écrit à la sortie. */
    public static final String HEADER = "X-Request-Id";

    /** Clé du MDC : nom du champ qui apparaît dans chaque ligne de log. */
    public static final String MDC_KEY = "requestId";

    /**
     * Seuls les caractères sûrs sont acceptés dans un identifiant fourni par le client : sans cela, un client
     * pourrait injecter des retours à la ligne et falsifier les logs (« log injection »).
     */
    private static final String FORMAT_VALIDE = "[A-Za-z0-9-]{8,64}";

    /**
     * Traite une requête : détermine l'identifiant, le publie, laisse la requête continuer, puis nettoie.
     *
     * @param request  requête entrante
     * @param response réponse sortante (reçoit l'en-tête X-Request-Id)
     * @param chain    suite de la chaîne de filtres
     * @throws ServletException erreur de servlet propagée
     * @throws IOException      erreur d'entrée-sortie propagée
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String id = request.getHeader(HEADER);
        if (id == null || !id.matches(FORMAT_VALIDE)) {
            id = UUID.randomUUID().toString(); // absent ou suspect : on en fabrique un
        }
        MDC.put(MDC_KEY, id);
        response.setHeader(HEADER, id);
        try {
            chain.doFilter(request, response);
        } finally {
            // Les threads du serveur sont réutilisés : sans nettoyage, l'identifiant fuirait vers la requête suivante.
            MDC.remove(MDC_KEY);
        }
    }
}
