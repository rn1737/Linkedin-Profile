package com.example.linkedinapi.client;

import com.example.linkedinapi.config.LinkedInConfig;
import com.example.linkedinapi.exception.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Component
public class LinkedInApiClient {

    private static final Logger log = LoggerFactory.getLogger(LinkedInApiClient.class);

    private static final String VOYAGER_DASH_DECORATION =
            "com.linkedin.voyager.dash.deco.identity.profile.FullProfileWithEntities-35";

    private final RestClient restClient;
    private final LinkedInConfig config;

    public LinkedInApiClient(RestClient restClient, LinkedInConfig config) {
        this.restClient = restClient;
        this.config = config;
    }

    /**
     * Executes direct HTTP calls to LinkedIn's reverse-engineered endpoints to retrieve raw profile data.
     * Tries Voyager Dash FullProfile endpoint first, falling back to ProfileView and authenticated page endpoints.
     *
     * @param vanityName the member's public profile identifier (e.g. "john-doe")
     * @return raw response body string (JSON or embedded JSON in HTML)
     */
    public String fetchRawProfile(String vanityName) {
        String cookieHeader = config.getCookieHeader();
        String csrfToken = config.getCsrfToken();

        // 1. Try Voyager Dash Profile with FullProfileWithEntities decoration
        try {
            String encodedVanity = URLEncoder.encode(vanityName, StandardCharsets.UTF_8);
            String dashUrl = String.format(
                    "/voyager/api/identity/dash/profiles?q=memberIdentity&memberIdentity=%s&decorationId=%s",
                    encodedVanity, VOYAGER_DASH_DECORATION
            );
            log.debug("Attempting Voyager Dash request for member: {}", vanityName);
            return executeGet(dashUrl, cookieHeader, csrfToken, "application/vnd.linkedin.normalized+json+2.1");
        } catch (LinkedInApiException e) {
            // If 404, 401, 403, or 429, don't retry outdated endpoints—rethrow directly
            if (e instanceof LinkedInProfileNotFoundException ||
                e instanceof LinkedInAuthException ||
                e instanceof LinkedInForbiddenException ||
                e instanceof LinkedInRateLimitException) {
                throw e;
            }
            log.warn("Voyager Dash endpoint failed with {}. Trying fallback endpoints for '{}'...", e.getMessage(), vanityName);
        }

        // 2. Try Voyager Dash Profile without decoration
        try {
            String encodedVanity = URLEncoder.encode(vanityName, StandardCharsets.UTF_8);
            String dashPlainUrl = String.format(
                    "/voyager/api/identity/dash/profiles?q=memberIdentity&memberIdentity=%s",
                    encodedVanity
            );
            log.debug("Attempting plain Voyager Dash request for member: {}", vanityName);
            return executeGet(dashPlainUrl, cookieHeader, csrfToken, "application/vnd.linkedin.normalized+json+2.1");
        } catch (LinkedInApiException e) {
            if (e instanceof LinkedInProfileNotFoundException ||
                e instanceof LinkedInAuthException ||
                e instanceof LinkedInForbiddenException ||
                e instanceof LinkedInRateLimitException) {
                throw e;
            }
            log.warn("Plain Voyager Dash endpoint failed. Trying legacy ProfileView for '{}'...", vanityName);
        }

        // 3. Try Legacy Voyager profileView endpoint
        try {
            String encodedVanity = URLEncoder.encode(vanityName, StandardCharsets.UTF_8);
            String profileViewUrl = String.format(
                    "/voyager/api/identity/profiles/%s/profileView",
                    encodedVanity
            );
            log.debug("Attempting Voyager profileView request for member: {}", vanityName);
            return executeGet(profileViewUrl, cookieHeader, csrfToken, MediaType.APPLICATION_JSON_VALUE);
        } catch (LinkedInApiException e) {
            if (e instanceof LinkedInProfileNotFoundException ||
                e instanceof LinkedInAuthException ||
                e instanceof LinkedInForbiddenException ||
                e instanceof LinkedInRateLimitException) {
                throw e;
            }
            log.warn("Voyager profileView endpoint failed. Attempting authenticated profile page fetch for '{}'...", vanityName);
        }

        // 4. Try Direct Authenticated Profile URL for embedded Voyager JSON payload
        try {
            String encodedVanity = URLEncoder.encode(vanityName, StandardCharsets.UTF_8);
            String pageUrl = String.format("/in/%s/", encodedVanity);
            log.debug("Attempting authenticated profile page fetch for member: {}", vanityName);
            return executeGet(pageUrl, cookieHeader, csrfToken, MediaType.TEXT_HTML_VALUE);
        } catch (LinkedInApiException e) {
            log.error("All direct LinkedIn endpoints failed for member '{}': {}", vanityName, e.getMessage());
            throw e;
        }
    }

    private String executeGet(String uri, String cookieHeader, String csrfToken, String acceptHeader) {
        try {
            return restClient.get()
                    .uri(uri)
                    .headers(headers -> {
                        if (cookieHeader != null && !cookieHeader.isBlank()) {
                            headers.set(HttpHeaders.COOKIE, cookieHeader);
                        }
                        if (csrfToken != null && !csrfToken.isBlank()) {
                            headers.set("csrf-token", csrfToken);
                        }
                        if (acceptHeader != null) {
                            headers.set(HttpHeaders.ACCEPT, acceptHeader);
                        }
                    })
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (request, response) -> {
                        int statusCode = response.getStatusCode().value();
                        log.warn("LinkedIn upstream returned HTTP status {} for URI: {}", statusCode, uri);

                        switch (statusCode) {
                            case 400 -> throw new LinkedInUpstreamException("LinkedIn upstream rejected the request syntax (HTTP 400).");
                            case 401 -> throw new LinkedInAuthException("LinkedIn session expired or invalid credentials provided (HTTP 401).");
                            case 403 -> throw new LinkedInForbiddenException("LinkedIn access forbidden. The account may have restricted permissions (HTTP 403).");
                            case 404 -> throw new LinkedInProfileNotFoundException("LinkedIn profile was not found (HTTP 404).");
                            case 429 -> throw new LinkedInRateLimitException("LinkedIn rate limit exceeded. Please back off before requesting again (HTTP 429).");
                            default -> throw new LinkedInUpstreamException("LinkedIn upstream returned error status: " + statusCode);
                        }
                    })
                    .body(String.class);
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();
            switch (status) {
                case 400 -> throw new LinkedInUpstreamException("LinkedIn upstream rejected the request syntax (HTTP 400).");
                case 401 -> throw new LinkedInAuthException("LinkedIn session expired or credentials invalid (HTTP 401).");
                case 403 -> throw new LinkedInForbiddenException("LinkedIn access forbidden (HTTP 403).");
                case 404 -> throw new LinkedInProfileNotFoundException("LinkedIn profile was not found (HTTP 404).");
                case 429 -> throw new LinkedInRateLimitException("LinkedIn rate limit exceeded (HTTP 429).");
                default -> throw new LinkedInUpstreamException("LinkedIn upstream error: " + ex.getMessage(), ex);
            }
        } catch (ResourceAccessException ex) {
            log.error("Network or timeout error when contacting LinkedIn: {}", ex.getMessage());
            throw new LinkedInUpstreamException("Unable to establish connection to LinkedIn endpoints: " + ex.getMessage(), ex);
        }
    }
}
