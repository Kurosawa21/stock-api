package com.stockapp.demo.devise.config;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.resilience.annotation.EnableResilientMethods;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

/**
 * Configuration du client HTTP vers le service externe de taux de change.
 *
 * <p>BUT : fabriquer un RestClient avec des DÉLAIS D'ATTENTE explicites (jamais d'appel sortant sans
 * délai), à partir des réglages typés de TauxChangeProperties, et activer le traitement des annotations
 * de résilience de Spring 7 (@Retryable).</p>
 */
@Configuration
@EnableResilientMethods // sans cette annotation, @Retryable est ignoré silencieusement
@EnableConfigurationProperties(TauxChangeProperties.class) // crée le bean de réglages à partir du YAML
public class RestClientConfig {

    /**
     * @param builderProvider constructeur fourni par Spring Boot s'il existe (il ajoute métriques et traçage) ; sinon un constructeur neuf
     * @param proprietes      réglages validés lus dans application.yaml (adresse et délais)
     * @return le client HTTP dédié au service de taux de change
     */
    @Bean
    RestClient tauxChangeRestClient(ObjectProvider<RestClient.Builder> builderProvider,
                                    TauxChangeProperties proprietes) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(proprietes.connectTimeout())   // délai de connexion
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(proprietes.readTimeout()); // délai de lecture
        return builderProvider.getIfAvailable(RestClient::builder)
                .baseUrl(proprietes.baseUrl())
                .requestFactory(requestFactory)
                .build();
    }
}