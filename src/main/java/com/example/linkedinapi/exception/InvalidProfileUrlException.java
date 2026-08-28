package com.example.linkedinapi.exception;

public class InvalidProfileUrlException extends LinkedInApiException {
    public InvalidProfileUrlException(String message) {
        super("INVALID_URL", message);
    }
}
