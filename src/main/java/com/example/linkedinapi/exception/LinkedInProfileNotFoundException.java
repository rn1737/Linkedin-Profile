package com.example.linkedinapi.exception;

public class LinkedInProfileNotFoundException extends LinkedInApiException {
    public LinkedInProfileNotFoundException(String message) {
        super("PROFILE_NOT_FOUND", message);
    }
}
