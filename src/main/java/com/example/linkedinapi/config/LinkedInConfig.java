package com.example.linkedinapi.config;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class LinkedInConfig {

    @Value("${linkedin.base-url:https://www.linkedin.com}")
    private String baseUrl;

    @Value("${linkedin.cookie:}")
    private String cookie;

    @Value("${linkedin.li-at:}")
    private String liAt;

    @Value("${linkedin.jsessionid:}")
    private String jsessionId;

    @Value("${linkedin.user-agent:Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36}")
    private String userAgent;

    @Value("${linkedin.connect-timeout-ms:10000}")
    private int connectTimeoutMs;

    @Value("${linkedin.read-timeout-ms:25000}")
    private int readTimeoutMs;

    public String getBaseUrl() {
        return baseUrl;
    }

    public String getUserAgent() {
        return userAgent;
    }

    /**
     * Resolves the combined Cookie header for LinkedIn requests.
     * Prefers explicit LINKEDIN_COOKIE if set, otherwise composes from LINKEDIN_LI_AT and LINKEDIN_JSESSIONID.
     */
    public String getCookieHeader() {
        if (cookie != null && !cookie.isBlank()) {
            return cookie.trim();
        }

        StringBuilder sb = new StringBuilder();
        if (liAt != null && !liAt.isBlank()) {
            sb.append("li_at=").append(liAt.trim()).append("; ");
        }
        if (jsessionId != null && !jsessionId.isBlank()) {
            String cleanJsessionId = jsessionId.trim();
            if (!cleanJsessionId.startsWith("\"")) {
                sb.append("JSESSIONID=\"").append(cleanJsessionId).append("\"; ");
            } else {
                sb.append("JSESSIONID=").append(cleanJsessionId).append("; ");
            }
        }
        return sb.toString().trim();
    }

    /**
     * Extracts and cleans the CSRF token needed for LinkedIn's 'csrf-token' header.
     * LinkedIn expects the JSESSIONID value with surrounding double-quotes stripped.
     */
    public String getCsrfToken() {
        if (jsessionId != null && !jsessionId.isBlank()) {
            return stripQuotes(jsessionId.trim());
        }

        String fullCookie = getCookieHeader();
        if (fullCookie.contains("JSESSIONID=")) {
            int start = fullCookie.indexOf("JSESSIONID=") + "JSESSIONID=".length();
            int end = fullCookie.indexOf(';', start);
            String token = (end == -1) ? fullCookie.substring(start) : fullCookie.substring(start, end);
            return stripQuotes(token.trim());
        }

        return "";
    }

    private String stripQuotes(String str) {
        if (str == null) return "";
        if (str.startsWith("\"") && str.endsWith("\"") && str.length() >= 2) {
            return str.substring(1, str.length() - 1);
        }
        return str;
    }

    @Bean
    public RestClient linkedInRestClient(RestClient.Builder builder) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(connectTimeoutMs));
        factory.setReadTimeout(Duration.ofMillis(readTimeoutMs));

        return builder
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .defaultHeader("User-Agent", userAgent)
                .defaultHeader("x-restli-protocol-version", "2.0.0")
                .defaultHeader("x-li-lang", "en_US")
                .defaultHeader("Accept", "application/vnd.linkedin.normalized+json+2.1, application/json;q=0.9, text/html;q=0.8, */*;q=0.5")
                .defaultHeader("Accept-Language", "en-US,en;q=0.9")
                .defaultHeader("Sec-Fetch-Dest", "empty")
                .defaultHeader("Sec-Fetch-Mode", "cors")
                .defaultHeader("Sec-Fetch-Site", "same-origin")
                .build();
    }
}
