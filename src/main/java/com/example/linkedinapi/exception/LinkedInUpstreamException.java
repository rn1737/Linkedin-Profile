package com.example.linkedinapi.exception;

public class LinkedInUpstreamException extends LinkedInApiException {
    public LinkedInUpstreamException(String message) {
        super("UPSTREAM_ERROR", message);
    }

    public LinkedInUpstreamException(String message, Throwable cause) {
        super("UPSTREAM_ERROR", message, cause);
    }
}
