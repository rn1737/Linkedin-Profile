package com.example.linkedinapi.exception;

public class LinkedInRateLimitException extends LinkedInApiException {
    public LinkedInRateLimitException(String message) {
        super("RATE_LIMITED", message);
    }
}
