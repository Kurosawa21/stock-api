package com.stockapp.demo.devise.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Réglages du client du service externe de taux de change (préfixe app.clients.taux-change).
 *
 * <p>BUT : regrouper en UN objet typé et validé ce qui était dispersé dans trois @Value. Si l'adresse
 * manque ou est vide, l'application refuse de démarrer, avec un message clair, au lieu d'échouer au premier appel.</p>
 *
 * @param baseUrl        adresse du service externe (obligatoire)
 * @param connectTimeout délai maximal pour établir la connexion (défaut : 2 secondes)
 * @param readTimeout    délai maximal pour recevoir la réponse (défaut : 3 secondes)
 */
@ConfigurationProperties(prefix = "app.clients.taux-change")
@Validated
public record TauxChangeProperties(
        @NotBlank String baseUrl,
        @NotNull @DefaultValue("2s") Duration connectTimeout,
        @NotNull @DefaultValue("3s") Duration readTimeout) {
}