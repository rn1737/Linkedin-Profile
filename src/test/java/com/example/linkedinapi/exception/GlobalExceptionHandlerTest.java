package com.example.linkedinapi.exception;

import com.example.linkedinapi.dto.LinkedInProfileResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("GlobalExceptionHandler Unit Tests")
class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler exceptionHandler;

    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler();
    }

    @Test
    @DisplayName("InvalidProfileUrlException maps to 400 with INVALID_URL")
    void handleInvalidUrl() {
        InvalidProfileUrlException ex = new InvalidProfileUrlException("Malformed URL");
        ResponseEntity<LinkedInProfileResponse> response = exceptionHandler.handleInvalidUrl(ex);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertFalse(response.getBody().success());
        assertEquals("INVALID_URL", response.getBody().error().code());
        assertEquals("Malformed URL", response.getBody().error().message());
    }

    @Test
    @DisplayName("LinkedInAuthException maps to 401 with AUTHENTICATION_FAILED")
    void handleAuthError() {
        LinkedInAuthException ex = new LinkedInAuthException("Session expired");
        ResponseEntity<LinkedInProfileResponse> response = exceptionHandler.handleAuthError(ex);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertFalse(response.getBody().success());
        assertEquals("AUTHENTICATION_FAILED", response.getBody().error().code());
        assertEquals("Session expired", response.getBody().error().message());
    }

    @Test
    @DisplayName("LinkedInForbiddenException maps to 403 with ACCESS_FORBIDDEN")
    void handleForbidden() {
        LinkedInForbiddenException ex = new LinkedInForbiddenException("Account restricted");
        ResponseEntity<LinkedInProfileResponse> response = exceptionHandler.handleForbidden(ex);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertNotNull(response.getBody());
        assertFalse(response.getBody().success());
        assertEquals("ACCESS_FORBIDDEN", response.getBody().error().code());
    }

    @Test
    @DisplayName("LinkedInProfileNotFoundException maps to 404 with PROFILE_NOT_FOUND")
    void handleNotFound() {
        LinkedInProfileNotFoundException ex = new LinkedInProfileNotFoundException("Member does not exist");
        ResponseEntity<LinkedInProfileResponse> response = exceptionHandler.handleNotFound(ex);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
        assertFalse(response.getBody().success());
        assertEquals("PROFILE_NOT_FOUND", response.getBody().error().code());
    }

    @Test
    @DisplayName("LinkedInRateLimitException maps to 429 with RATE_LIMITED")
    void handleRateLimit() {
        LinkedInRateLimitException ex = new LinkedInRateLimitException("Too many requests");
        ResponseEntity<LinkedInProfileResponse> response = exceptionHandler.handleRateLimit(ex);

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, response.getStatusCode());
        assertNotNull(response.getBody());
        assertFalse(response.getBody().success());
        assertEquals("RATE_LIMITED", response.getBody().error().code());
    }

    @Test
    @DisplayName("LinkedInUpstreamException maps to 502 with UPSTREAM_ERROR")
    void handleUpstreamError() {
        LinkedInUpstreamException ex = new LinkedInUpstreamException("Connection reset");
        ResponseEntity<LinkedInProfileResponse> response = exceptionHandler.handleUpstreamError(ex);

        assertEquals(HttpStatus.BAD_GATEWAY, response.getStatusCode());
        assertNotNull(response.getBody());
        assertFalse(response.getBody().success());
        assertEquals("UPSTREAM_ERROR", response.getBody().error().code());
    }

    @Test
    @DisplayName("Unexpected Exception maps to 500 without leaking stack traces or sensitive details")
    void handleGeneralException() {
        Exception ex = new NullPointerException("Secret database connection string: db://user:password@internal");
        ResponseEntity<LinkedInProfileResponse> response = exceptionHandler.handleGeneralException(ex);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNotNull(response.getBody());
        assertFalse(response.getBody().success());
        assertEquals("INTERNAL_SERVER_ERROR", response.getBody().error().code());
        // Verify no credentials or internal messages leaked
        assertFalse(response.getBody().error().message().contains("Secret"));
        assertFalse(response.getBody().error().message().contains("password"));
        assertEquals("An unexpected error occurred while processing the request.", response.getBody().error().message());
    }
}
