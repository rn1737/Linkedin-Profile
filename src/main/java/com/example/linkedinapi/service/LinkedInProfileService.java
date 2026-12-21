package com.example.linkedinapi.service;

import com.example.linkedinapi.client.LinkedInApiClient;
import com.example.linkedinapi.dto.ProfileDto;
import com.example.linkedinapi.mapper.LinkedInProfileMapper;
import com.example.linkedinapi.util.LinkedInUrlValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class LinkedInProfileService {

    private static final Logger log = LoggerFactory.getLogger(LinkedInProfileService.class);

    private final LinkedInApiClient apiClient;
    private final LinkedInProfileMapper mapper;

    public LinkedInProfileService(LinkedInApiClient apiClient, LinkedInProfileMapper mapper) {
        this.apiClient = apiClient;
        this.mapper = mapper;
    }

    /**
     * Orchestrates the profile retrieval workflow:
     * 1. Validates the profile URL and extracts the vanity identifier
     * 2. Issues direct HTTP requests to reverse-engineered LinkedIn endpoints
     * 3. Maps and normalizes the LinkedIn JSON payload into structured DTOs
     *
     * @param inputUrl raw LinkedIn profile URL from user request
     * @return structured, normalized ProfileDto
     */
    public ProfileDto getProfile(String inputUrl) {
        // Step 1: Validate URL and extract member vanity name
        String vanityName = LinkedInUrlValidator.extractVanityName(inputUrl);
        String canonicalUrl = LinkedInUrlValidator.normalizeUrl(inputUrl);

        log.info("Processing profile fetch request for member vanity: {}", vanityName);

        // Step 2: Fetch raw profile data directly from LinkedIn endpoints via RestClient
        String rawResponse = apiClient.fetchRawProfile(vanityName);

        // Step 3: Map response into standardized domain DTO
        ProfileDto profileDto = mapper.mapToProfileDto(rawResponse, canonicalUrl, vanityName);

        log.info("Successfully fetched and normalized profile for member '{}': name='{}', headline='{}'",
                vanityName, profileDto.name(), profileDto.headline());

        return profileDto;
    }
}

console.log("ritesh ranka Profile Photo updated");