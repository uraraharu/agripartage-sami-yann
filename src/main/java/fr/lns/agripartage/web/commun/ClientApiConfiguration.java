package fr.lns.agripartage.web.commun;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClient;

/**
 * Client HTTP commun de la couche web : un {@link RestClient} dont l'URL de base est
 * {@code agripartage.api.url} et dont toute réponse en erreur devient une {@link ErreurApiException}
 * (ou une {@link NonAuthentifieException} pour un 401). Il transmet le jeton de l'utilisateur connecté.
 * <p>
 * Chaque {@code <Feature>ClientApi} reçoit ce client par injection et n'appelle que des chemins
 * relatifs ({@code /api/<features>}). Les délais de connexion et de lecture sont fixés par
 * {@code spring.http.client.connect-timeout} et {@code spring.http.client.read-timeout}.
 */
@Configuration
@EnableConfigurationProperties(ApiProprietes.class)
public class ClientApiConfiguration {

    @Bean
    public RestClient clientApi(RestClient.Builder constructeur, ApiProprietes proprietes, ObjectMapper lecteurJson) {
        return constructeur
                .baseUrl(proprietes.url())
                .defaultStatusHandler(HttpStatusCode::isError, new TraducteurErreursApi(lecteurJson))
                .requestInterceptor(new TransmissionJeton())
                .build();
    }
}
