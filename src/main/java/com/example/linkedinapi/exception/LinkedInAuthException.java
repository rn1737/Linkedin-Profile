package com.example.linkedinapi.exception;

public class LinkedInAuthException extends LinkedInApiException {
    public LinkedInAuthException(String message) {
        super("AUTHENTICATION_FAILED", message);
    }

    public LinkedInAuthException(String message, Throwable cause) {
        super("AUTHENTICATION_FAILED", message, cause);
    }
}
