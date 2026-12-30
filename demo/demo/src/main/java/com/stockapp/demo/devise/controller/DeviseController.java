package com.stockapp.demo.devise.controller;

import com.stockapp.demo.devise.dto.TauxResponse;
import com.stockapp.demo.devise.service.TauxChangeService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.Locale;

/**
 * Point d'entrée HTTP des taux de change : GET /api/devises/taux?de=CAD&vers=USD.
 *
 * <p>BUT : exposer la conversion aux utilisateurs authentifiés (ADMIN ou GESTIONNAIRE). Le contrôleur ne
 * contient aucune logique : il normalise les paramètres et délègue au service.</p>
 */
@RestController
@RequestMapping("/api/devises")
@PreAuthorize("hasAnyRole('ADMIN', 'GESTIONNAIRE')")
public class DeviseController {

    /** Service qui applique validation, disjoncteur et appel externe. */
    private final TauxChangeService service;

    /** @param service service de taux de change */
    public DeviseController(TauxChangeService service) {
        this.service = service;
    }

    /**
     * @param de   devise de départ (accepte minuscules : "cad" devient "CAD")
     * @param vers devise d'arrivée
     * @return le taux de change
     */
    @GetMapping("/taux")
    public TauxResponse taux(@RequestParam String de, @RequestParam String vers) {
        String depart = de.toUpperCase(Locale.ROOT);
        String arrivee = vers.toUpperCase(Locale.ROOT);
        BigDecimal taux = service.taux(depart, arrivee);
        return new TauxResponse(depart, arrivee, taux);
    }
}