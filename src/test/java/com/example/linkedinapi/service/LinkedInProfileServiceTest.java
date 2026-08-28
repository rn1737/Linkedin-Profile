package com.example.linkedinapi.service;

import com.example.linkedinapi.client.LinkedInApiClient;
import com.example.linkedinapi.dto.ProfileDto;
import com.example.linkedinapi.exception.InvalidProfileUrlException;
import com.example.linkedinapi.exception.LinkedInAuthException;
import com.example.linkedinapi.exception.LinkedInProfileNotFoundException;
import com.example.linkedinapi.mapper.LinkedInProfileMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("LinkedInProfileService Tests")
class LinkedInProfileServiceTest {

    @Mock
    private LinkedInApiClient apiClient;

    @Mock
    private LinkedInProfileMapper mapper;

    @InjectMocks
    private LinkedInProfileService profileService;

    @Test
    @DisplayName("Should successfully coordinate validation, client fetch, and mapping")
    void shouldFetchAndReturnProfileSuccessfully() {
        String inputUrl = "https://www.linkedin.com/in/satyanadella/";
        String canonicalUrl = "https://www.linkedin.com/in/satyanadella/";
        String vanity = "satyanadella";
        String mockRawResponse = "{\"mock\": true}";

        ProfileDto expectedDto = new ProfileDto(
                canonicalUrl,
                "Satya Nadella",
                "Satya",
                "Nadella",
                "CEO at Microsoft",
                "Seattle",
                "About Satya",
                "https://image.url",
                null,
                "CEO at Microsoft",
                Collections.emptyList(),
                Collections.emptyList(),
                Collections.emptyList(),
                Collections.emptyList(),
                Collections.emptyList()
        );

        when(apiClient.fetchRawProfile(vanity)).thenReturn(mockRawResponse);
        when(mapper.mapToProfileDto(mockRawResponse, canonicalUrl, vanity)).thenReturn(expectedDto);

        ProfileDto result = profileService.getProfile(inputUrl);

        assertNotNull(result);
        assertEquals("Satya Nadella", result.name());
        assertEquals("CEO at Microsoft", result.headline());

        verify(apiClient, times(1)).fetchRawProfile(vanity);
        verify(mapper, times(1)).mapToProfileDto(mockRawResponse, canonicalUrl, vanity);
    }

    @Test
    @DisplayName("Should reject invalid URLs without hitting API client")
    void shouldRejectInvalidUrlWithoutHittingApiClient() {
        String invalidUrl = "https://google.com/in/invalid";

        assertThrows(InvalidProfileUrlException.class, () -> profileService.getProfile(invalidUrl));

        verifyNoInteractions(apiClient);
        verifyNoInteractions(mapper);
    }

    @Test
    @DisplayName("Should propagate LinkedInAuthException from client")
    void shouldPropagateAuthException() {
        String url = "https://www.linkedin.com/in/satyanadella";
        when(apiClient.fetchRawProfile("satyanadella"))
                .thenThrow(new LinkedInAuthException("Invalid credentials"));

        assertThrows(LinkedInAuthException.class, () -> profileService.getProfile(url));
        verify(apiClient, times(1)).fetchRawProfile("satyanadella");
        verifyNoInteractions(mapper);
    }

    @Test
    @DisplayName("Should propagate LinkedInProfileNotFoundException from client")
    void shouldPropagateProfileNotFoundException() {
        String url = "https://www.linkedin.com/in/nonexistent-user-12345";
        when(apiClient.fetchRawProfile("nonexistent-user-12345"))
                .thenThrow(new LinkedInProfileNotFoundException("Profile not found"));

        assertThrows(LinkedInProfileNotFoundException.class, () -> profileService.getProfile(url));
        verify(apiClient, times(1)).fetchRawProfile("nonexistent-user-12345");
        verifyNoInteractions(mapper);
    }
}
