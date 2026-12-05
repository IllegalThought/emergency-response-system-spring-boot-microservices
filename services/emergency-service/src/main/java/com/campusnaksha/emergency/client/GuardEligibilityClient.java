
package com.campusnaksha.emergency.client;

import java.time.Duration;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.campusnaksha.emergency.exception.GuardIdentityUnavailableException;
import com.campusnaksha.emergency.exception.InvalidGuardAccountException;

@Component
public class GuardEligibilityClient {

    private final RestClient restClient;

    public GuardEligibilityClient(
            RestClient.Builder builder,
            @Value("${clients.identity.base-url}")
            String identityBaseUrl
    ) {
        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(3));

        this.restClient = builder
                .baseUrl(identityBaseUrl)
                .requestFactory(factory)
                .build();
    }

    public void verify(
            UUID userId,
            String adminAccessToken
    ) {

        if (adminAccessToken == null
                || adminAccessToken.isBlank()) {
            throw new GuardIdentityUnavailableException(
                    "A validated ADMIN token is required."
            );
        }

        GuardEligibilityResponse response;

        try {
            response = restClient
                    .get()
                    .uri(
                            "/api/admin/users/{userId}/guard-eligibility",
                            userId
                    )
                    .headers(headers ->
                            headers.setBearerAuth(adminAccessToken)
                    )
                    .retrieve()
                    .body(GuardEligibilityResponse.class);

        } catch (HttpClientErrorException.NotFound ex) {
            throw new InvalidGuardAccountException(
                    "The specified user does not exist."
            );

        } catch (RestClientException ex) {
            throw new GuardIdentityUnavailableException(
                    "Unable to verify the user with Identity Service.",
                    ex
            );
        }

        if (response == null
                || !userId.equals(response.userId())) {
            throw new GuardIdentityUnavailableException(
                    "Identity Service returned an invalid verification response."
            );
        }

        if (!"GUARD".equals(response.role())) {
            throw new InvalidGuardAccountException(
                    "The specified user does not have the GUARD role."
            );
        }

        if (!response.enabled()) {
            throw new InvalidGuardAccountException(
                    "The GUARD account is disabled."
            );
        }
    }
}
