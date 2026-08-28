package com.example.linkedinapi.exception;

import com.example.linkedinapi.dto.LinkedInProfileResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(InvalidProfileUrlException.class)
    public ResponseEntity<LinkedInProfileResponse> handleInvalidUrl(InvalidProfileUrlException ex) {
        log.warn("Invalid profile URL: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(LinkedInProfileResponse.ofError(ex.getErrorCode(), ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<LinkedInProfileResponse> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .orElse("Validation failed");
        log.warn("Request validation failed: {}", message);
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(LinkedInProfileResponse.ofError("INVALID_REQUEST", message));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<LinkedInProfileResponse> handleUnreadableBody(HttpMessageNotReadableException ex) {
        log.warn("Malformed JSON body in request");
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(LinkedInProfileResponse.ofError("MALFORMED_JSON", "Request body is invalid or malformed."));
    }

    @ExceptionHandler(LinkedInAuthException.class)
    public ResponseEntity<LinkedInProfileResponse> handleAuthError(LinkedInAuthException ex) {
        log.error("LinkedIn authentication failed: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(LinkedInProfileResponse.ofError(ex.getErrorCode(), ex.getMessage()));
    }

    @ExceptionHandler(LinkedInForbiddenException.class)
    public ResponseEntity<LinkedInProfileResponse> handleForbidden(LinkedInForbiddenException ex) {
        log.warn("LinkedIn access forbidden: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(LinkedInProfileResponse.ofError(ex.getErrorCode(), ex.getMessage()));
    }

    @ExceptionHandler(LinkedInProfileNotFoundException.class)
    public ResponseEntity<LinkedInProfileResponse> handleNotFound(LinkedInProfileNotFoundException ex) {
        log.info("LinkedIn profile not found: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(LinkedInProfileResponse.ofError(ex.getErrorCode(), ex.getMessage()));
    }

    @ExceptionHandler(LinkedInRateLimitException.class)
    public ResponseEntity<LinkedInProfileResponse> handleRateLimit(LinkedInRateLimitException ex) {
        log.warn("LinkedIn rate limit exceeded: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.TOO_MANY_REQUESTS)
                .body(LinkedInProfileResponse.ofError(ex.getErrorCode(), ex.getMessage()));
    }

    @ExceptionHandler(LinkedInUpstreamException.class)
    public ResponseEntity<LinkedInProfileResponse> handleUpstreamError(LinkedInUpstreamException ex) {
        log.error("LinkedIn upstream service failure: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.BAD_GATEWAY)
                .body(LinkedInProfileResponse.ofError(ex.getErrorCode(), ex.getMessage()));
    }

    @ExceptionHandler(LinkedInApiException.class)
    public ResponseEntity<LinkedInProfileResponse> handleGenericLinkedInApi(LinkedInApiException ex) {
        log.error("LinkedIn API error: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(LinkedInProfileResponse.ofError(ex.getErrorCode(), ex.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<LinkedInProfileResponse> handleGeneralException(Exception ex) {
        log.error("Unhandled internal server error: ", ex);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(LinkedInProfileResponse.ofError("INTERNAL_SERVER_ERROR", "An unexpected error occurred while processing the request."));
    }
}
