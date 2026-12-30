package com.stockapp.demo.devise.exception;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Traduit les exceptions de la fonctionnalité « devise » en réponses ProblemDetail (RFC 9457).
 *
 * <p>BUT : garder le format d'erreur de l'API sans modifier GlobalExceptionHandler. HIGHEST_PRECEDENCE :
 * ce gestionnaire est consulté AVANT le gestionnaire général (@ExceptionHandler(Exception.class)), qui
 * transformerait sinon ces erreurs en 500.</p>
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class DeviseExceptionHandler {

    /**
     * @param ex devise mal formée ou inconnue
     * @return 400 avec le message (sûr : il est écrit par nous)
     */
    @ExceptionHandler(DeviseInvalideException.class)
    public ProblemDetail handleDeviseInvalide(DeviseInvalideException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Devise invalide");
        return problem;
    }

    /**
     * @param ex panne du service externe
     * @return 503 avec un message générique (la cause technique reste dans les logs, jamais dans la réponse)
     */
    @ExceptionHandler(ServiceExterneIndisponibleException.class)
    public ProblemDetail handleIndisponible(ServiceExterneIndisponibleException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "Le service de taux de change est momentanément indisponible. Réessayez plus tard.");
        problem.setTitle("Service externe indisponible");
        return problem;
    }
}