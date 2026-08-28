package com.example.linkedinapi.exception;

public abstract class LinkedInApiException extends RuntimeException {
    private final String errorCode;

    public LinkedInApiException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public LinkedInApiException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
