package com.example.linkedinapi.exception;

public class LinkedInForbiddenException extends LinkedInApiException {
    public LinkedInForbiddenException(String message) {
        super("ACCESS_FORBIDDEN", message);
    }
}
