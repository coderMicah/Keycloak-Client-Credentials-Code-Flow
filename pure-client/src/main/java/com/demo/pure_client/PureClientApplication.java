package com.demo.pure_client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.InMemoryOAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProvider;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.web.client.RestTemplate;

/**
 * Main Spring Boot application for a pure OAuth2 client using client credentials flow.

 * This application demonstrates how to obtain an access token from an OAuth2 Authorization Server
 * (such as Keycloak) and call a secured resource server endpoint using Spring Security OAuth2 client.


 * Beans defined in this class:
 *     {@link RestTemplate} - used to make HTTP requests to the resource server.
 *     {@link OAuth2AuthorizedClientService} - in-memory storage for authorized OAuth2 clients.
 *     {@link OAuth2AuthorizedClientManager} - manages OAuth2 client authorization and token acquisition.
 *     {@link CommandLineRunner} - executes on application startup and calls the secured resource server.
 */
@SpringBootApplication
public class PureClientApplication {

    /**
     * Main method to start the Spring Boot application.
     *
     * @param args command line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(PureClientApplication.class, args);
    }

    /**
     * Creates a {@link RestTemplate} bean for making HTTP requests.
     *
     * @return a new RestTemplate instance
     */
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }

    /**
     * Creates an in-memory {@link OAuth2AuthorizedClientService} to store authorized clients.
     *
     * @param clientRegistrationRepository repository of client registrations
     * @return in-memory OAuth2AuthorizedClientService
     */
    @Bean
    public OAuth2AuthorizedClientService oAuth2AuthorizedClientService(
            ClientRegistrationRepository clientRegistrationRepository) {
        return new InMemoryOAuth2AuthorizedClientService(clientRegistrationRepository);
    }

    /**
     * Configures an {@link OAuth2AuthorizedClientManager} to manage OAuth2 clients.
     * Uses client credentials flow for authorization.
     *
     * @param clientRegistrationRepository repository of client registrations
     * @param authorizedClientService      service to store authorized clients
     * @return configured OAuth2AuthorizedClientManager
     */
    @Bean
    public OAuth2AuthorizedClientManager authorizedClientManager(
            ClientRegistrationRepository clientRegistrationRepository,
            OAuth2AuthorizedClientService authorizedClientService) {

        var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(
                clientRegistrationRepository, authorizedClientService);

        OAuth2AuthorizedClientProvider provider = OAuth2AuthorizedClientProviderBuilder.builder()
                .clientCredentials()
                .build();
        manager.setAuthorizedClientProvider(provider);
        return manager;
    }

    /**
     * CommandLineRunner that runs on application startup.
     * It obtains an access token using the configured OAuth2 client,
     * sets it in the Authorization header, and calls a secured resource server endpoint.
     *
     * @param authorizedClientManager OAuth2AuthorizedClientManager to obtain access tokens
     * @param restTemplate            RestTemplate for HTTP requests
     * @param service2Url             URL of the resource server
     * @return a CommandLineRunner that performs the API call
     */
    @Bean
    public CommandLineRunner run(
            OAuth2AuthorizedClientManager authorizedClientManager,
            RestTemplate restTemplate,
            @Value("${service2.url}") String service2Url) {

        return args -> {
            // Build authorization request for client credentials flow
            var authRequest = OAuth2AuthorizeRequest.withClientRegistrationId("keycloak-client")
                    .principal("machine")
                    .build();

            // Authorize and obtain access token
            var authorizedClient = authorizedClientManager.authorize(authRequest);
            String accessToken = authorizedClient.getAccessToken().getTokenValue();

            // Set the access token in HTTP headers
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(accessToken);

            // Call the secured resource server endpoint
            var response = restTemplate.exchange(
                    service2Url + "/data",
                    HttpMethod.GET,
                    new HttpEntity<>(headers),
                    String.class
            );

            System.out.println("Response from Resource Server: " + response);
        };
    }
}
