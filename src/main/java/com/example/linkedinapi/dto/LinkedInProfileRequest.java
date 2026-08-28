package com.example.linkedinapi.dto;

import jakarta.validation.constraints.NotBlank;

public record LinkedInProfileRequest(
    @NotBlank(message = "profileUrl must not be blank")
    String profileUrl
) {}
