package com.example.linkedinapi.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record LinkedInProfileResponse(
    boolean success,
    ProfileDto profile,
    ApiErrorDto error
) {
    public static LinkedInProfileResponse ofSuccess(ProfileDto profile) {
        return new LinkedInProfileResponse(true, profile, null);
    }

    public static LinkedInProfileResponse ofError(String code, String message) {
        return new LinkedInProfileResponse(false, null, new ApiErrorDto(code, message));
    }
}
