package com.example.linkedinapi.controller;

import com.example.linkedinapi.dto.LinkedInProfileRequest;
import com.example.linkedinapi.dto.ProfileDto;
import com.example.linkedinapi.exception.*;
import com.example.linkedinapi.service.LinkedInProfileService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(LinkedInProfileController.class)
@Import(GlobalExceptionHandler.class)
@DisplayName("LinkedInProfileController WebMvc Tests")
class LinkedInProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private LinkedInProfileService profileService;

    @Test
    @DisplayName("POST /api/linkedin/profile with valid URL should return 200 and structured profile")
    void shouldReturnProfileOnValidPost() throws Exception {
        String profileUrl = "https://www.linkedin.com/in/satyanadella/";
        ProfileDto mockDto = new ProfileDto(
                profileUrl,
                "Satya Nadella",
                "Satya",
                "Nadella",
                "Chairman and CEO at Microsoft",
                "Greater Seattle Area",
                "CEO summary",
                "https://media.licdn.com/dms/image/satya.jpg",
                null,
                "Chairman and CEO at Microsoft",
                Collections.emptyList(),
                Collections.emptyList(),
                Collections.emptyList(),
                Collections.emptyList(),
                Collections.emptyList()
        );

        when(profileService.getProfile(profileUrl)).thenReturn(mockDto);

        LinkedInProfileRequest request = new LinkedInProfileRequest(profileUrl);

        mockMvc.perform(post("/api/linkedin/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.profile.url").value(profileUrl))
                .andExpect(jsonPath("$.profile.name").value("Satya Nadella"))
                .andExpect(jsonPath("$.profile.headline").value("Chairman and CEO at Microsoft"))
                .andExpect(jsonPath("$.error").doesNotExist());
    }

    @Test
    @DisplayName("POST /api/linkedin/profile with blank URL should return 400 Bad Request")
    void shouldReturn400WhenUrlIsBlank() throws Exception {
        LinkedInProfileRequest request = new LinkedInProfileRequest("");

        mockMvc.perform(post("/api/linkedin/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.error.message").exists());
    }

    @Test
    @DisplayName("POST /api/linkedin/profile with non-LinkedIn URL should return 400 and INVALID_URL")
    void shouldReturn400WhenUrlIsInvalidDomain() throws Exception {
        String invalidUrl = "https://github.com/satyanadella";
        when(profileService.getProfile(invalidUrl))
                .thenThrow(new InvalidProfileUrlException("URL host must be a valid LinkedIn domain"));

        LinkedInProfileRequest request = new LinkedInProfileRequest(invalidUrl);

        mockMvc.perform(post("/api/linkedin/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("INVALID_URL"))
                .andExpect(jsonPath("$.error.message").value("URL host must be a valid LinkedIn domain"));
    }

    @Test
    @DisplayName("POST /api/linkedin/profile when auth fails should return 401 and AUTHENTICATION_FAILED")
    void shouldReturn401WhenAuthFails() throws Exception {
        String profileUrl = "https://www.linkedin.com/in/satyanadella/";
        when(profileService.getProfile(anyString()))
                .thenThrow(new LinkedInAuthException("LinkedIn session expired or credentials invalid (HTTP 401)."));

        LinkedInProfileRequest request = new LinkedInProfileRequest(profileUrl);

        mockMvc.perform(post("/api/linkedin/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("AUTHENTICATION_FAILED"))
                .andExpect(jsonPath("$.error.message").exists());
    }

    @Test
    @DisplayName("POST /api/linkedin/profile when profile not found should return 404 and PROFILE_NOT_FOUND")
    void shouldReturn404WhenProfileNotFound() throws Exception {
        String profileUrl = "https://www.linkedin.com/in/unknown-user-9999/";
        when(profileService.getProfile(anyString()))
                .thenThrow(new LinkedInProfileNotFoundException("LinkedIn profile was not found (HTTP 404)."));

        LinkedInProfileRequest request = new LinkedInProfileRequest(profileUrl);

        mockMvc.perform(post("/api/linkedin/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("PROFILE_NOT_FOUND"));
    }

    @Test
    @DisplayName("POST /api/linkedin/profile when rate limited should return 429 and RATE_LIMITED")
    void shouldReturn429WhenRateLimited() throws Exception {
        String profileUrl = "https://www.linkedin.com/in/satyanadella/";
        when(profileService.getProfile(anyString()))
                .thenThrow(new LinkedInRateLimitException("LinkedIn rate limit exceeded (HTTP 429)."));

        LinkedInProfileRequest request = new LinkedInProfileRequest(profileUrl);

        mockMvc.perform(post("/api/linkedin/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("RATE_LIMITED"));
    }

    @Test
    @DisplayName("POST /api/linkedin/profile when upstream fails should return 502 and UPSTREAM_ERROR")
    void shouldReturn502WhenUpstreamFails() throws Exception {
        String profileUrl = "https://www.linkedin.com/in/satyanadella/";
        when(profileService.getProfile(anyString()))
                .thenThrow(new LinkedInUpstreamException("LinkedIn upstream returned error status: 500"));

        LinkedInProfileRequest request = new LinkedInProfileRequest(profileUrl);

        mockMvc.perform(post("/api/linkedin/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("UPSTREAM_ERROR"));
    }
}
