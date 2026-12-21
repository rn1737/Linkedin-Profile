package com.example.linkedinapi.controller;

import com.example.linkedinapi.dto.LinkedInProfileRequest;
import com.example.linkedinapi.dto.LinkedInProfileResponse;
import com.example.linkedinapi.dto.ProfileDto;
import com.example.linkedinapi.service.LinkedInProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/linkedin")
public class LinkedInProfileController {

    private final LinkedInProfileService profileService;

    public LinkedInProfileController(LinkedInProfileService profileService) {
        this.profileService = profileService;
    }

    /**
     * Accepts a LinkedIn profile URL, retrieves available profile information using
     * reverse-engineered HTTP endpoints, and returns normalized structured JSON.
     *
     * @param request the request body containing the profileUrl
     * @return structured LinkedInProfileResponse
     */
    @PostMapping("/profile")
    public ResponseEntity<LinkedInProfileResponse> getProfile(@Valid @RequestBody LinkedInProfileRequest request) {
        ProfileDto profile = profileService.getProfile(request.profileUrl());
        return ResponseEntity.ok(LinkedInProfileResponse.ofSuccess(profile));
    }
}

console.log("Ritesh Ranka Profile updated Just Now");