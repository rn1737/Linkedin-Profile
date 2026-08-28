package com.example.linkedinapi;

import com.example.linkedinapi.dto.LinkedInProfileRequest;
import com.example.linkedinapi.dto.LinkedInProfileResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisplayName("LinkedIn Profile API Integration Tests")
class LinkedInProfileIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    @DisplayName("GET /health should return 200 and status UP")
    void healthEndpointShouldReturnUp() {
        ResponseEntity<Map> response = restTemplate.getForEntity("/health", Map.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("UP", response.getBody().get("status"));
        assertEquals("LinkedIn Profile REST API", response.getBody().get("service"));
    }

    @Test
    @DisplayName("POST /api/linkedin/profile with invalid domain should return 400 Bad Request")
    void invalidUrlShouldReturn400BadRequest() {
        LinkedInProfileRequest request = new LinkedInProfileRequest("https://google.com/in/satyanadella");

        ResponseEntity<LinkedInProfileResponse> response = restTemplate.postForEntity(
                "/api/linkedin/profile",
                request,
                LinkedInProfileResponse.class
        );

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertFalse(response.getBody().success());
        assertNotNull(response.getBody().error());
        assertEquals("INVALID_URL", response.getBody().error().code());
    }

    @Test
    @DisplayName("POST /api/linkedin/profile with blank body should return 400 Bad Request")
    void blankBodyShouldReturn400BadRequest() {
        LinkedInProfileRequest request = new LinkedInProfileRequest("");

        ResponseEntity<LinkedInProfileResponse> response = restTemplate.postForEntity(
                "/api/linkedin/profile",
                request,
                LinkedInProfileResponse.class
        );

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertFalse(response.getBody().success());
        assertEquals("INVALID_REQUEST", response.getBody().error().code());
    }
}
