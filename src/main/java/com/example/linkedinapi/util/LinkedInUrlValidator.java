package com.example.linkedinapi.util;

import com.example.linkedinapi.exception.InvalidProfileUrlException;
import java.net.URI;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LinkedInUrlValidator {

    // Matches valid LinkedIn hosts: linkedin.com, www.linkedin.com, [country].linkedin.com
    private static final Pattern HOST_PATTERN = Pattern.compile(
            "^(?:[a-zA-Z0-9-]+\\.)?linkedin\\.com$",
            Pattern.CASE_INSENSITIVE
    );

    // Matches /in/{vanityName} where vanity name contains alphanumeric, hyphens, and percent encodings
    private static final Pattern PROFILE_PATH_PATTERN = Pattern.compile(
            "^/in/([a-zA-Z0-9%_-]+)/?$",
            Pattern.CASE_INSENSITIVE
    );

    private LinkedInUrlValidator() {}

    /**
     * Validates that the provided URL is a valid LinkedIn profile URL and returns the extracted vanity name.
     *
     * @param url the LinkedIn profile URL string
     * @return the extracted vanity name (e.g. "john-doe")
     * @throws InvalidProfileUrlException if the URL is null, blank, malformed, or not a valid LinkedIn profile URL
     */
    public static String extractVanityName(String url) {
        if (url == null || url.isBlank()) {
            throw new InvalidProfileUrlException("Profile URL must not be empty or blank.");
        }

        String trimmedUrl = url.trim();

        // Ensure scheme exists, default to https if scheme is missing
        if (!trimmedUrl.startsWith("http://") && !trimmedUrl.startsWith("https://")) {
            trimmedUrl = "https://" + trimmedUrl;
        }

        URI uri;
        try {
            uri = URI.create(trimmedUrl);
        } catch (Exception e) {
            throw new InvalidProfileUrlException("Malformed profile URL: " + url);
        }

        String scheme = uri.getScheme();
        if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
            throw new InvalidProfileUrlException("Invalid URL protocol. Only HTTP and HTTPS are allowed.");
        }

        String host = uri.getHost();
        if (host == null || !HOST_PATTERN.matcher(host).matches()) {
            throw new InvalidProfileUrlException("URL host must be a valid LinkedIn domain (e.g. linkedin.com or www.linkedin.com).");
        }

        String path = uri.getPath();
        if (path == null) {
            throw new InvalidProfileUrlException("URL does not contain a valid path.");
        }

        Matcher matcher = PROFILE_PATH_PATTERN.matcher(path);
        if (!matcher.matches()) {
            throw new InvalidProfileUrlException("URL path must match the LinkedIn profile pattern '/in/{vanityName}'. Provided path: " + path);
        }

        String vanityName = matcher.group(1);
        if (vanityName == null || vanityName.isBlank()) {
            throw new InvalidProfileUrlException("Profile vanity name could not be extracted from URL.");
        }

        return vanityName;
    }

    /**
     * Normalizes a valid profile URL to canonical form: https://www.linkedin.com/in/{vanityName}/
     *
     * @param url the raw input URL
     * @return canonical profile URL string
     */
    public static String normalizeUrl(String url) {
        String vanity = extractVanityName(url);
        return "https://www.linkedin.com/in/" + vanity + "/";
    }

    /**
     * Checks if a URL is valid without throwing an exception.
     *
     * @param url the URL to test
     * @return true if valid, false otherwise
     */
    public static boolean isValid(String url) {
        try {
            extractVanityName(url);
            return true;
        } catch (InvalidProfileUrlException e) {
            return false;
        }
    }
}
