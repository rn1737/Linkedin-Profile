package com.example.linkedinapi.util;

import com.example.linkedinapi.exception.InvalidProfileUrlException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("LinkedInUrlValidator Tests")
class LinkedInUrlValidatorTest {

    @Nested
    @DisplayName("Valid LinkedIn Profile URLs")
    class ValidUrls {

        @ParameterizedTest(name = "Should accept valid URL: {0}")
        @ValueSource(strings = {
                "https://www.linkedin.com/in/satyanadella",
                "https://www.linkedin.com/in/satyanadella/",
                "http://www.linkedin.com/in/satyanadella",
                "https://linkedin.com/in/satyanadella",
                "http://linkedin.com/in/satyanadella/",
                "https://in.linkedin.com/in/satyanadella",
                "https://uk.linkedin.com/in/satyanadella/",
                "https://ca.linkedin.com/in/satyanadella",
                "https://www.linkedin.com/in/satyanadella?trk=profile-badge",
                "https://www.linkedin.com/in/satyanadella/?originalSubdomain=in",
                "https://www.linkedin.com/in/satyanadella#skills",
                "https://www.linkedin.com/in/john-doe-123456789/",
                "www.linkedin.com/in/satyanadella",
                "linkedin.com/in/satyanadella/"
        })
        void shouldExtractVanityNameSuccessfully(String url) {
            String vanity = LinkedInUrlValidator.extractVanityName(url);
            assertNotNull(vanity);
            assertTrue(vanity.startsWith("satya") || vanity.startsWith("john"));
        }

        @Test
        void shouldNormalizeToCanonicalForm() {
            String normalized = LinkedInUrlValidator.normalizeUrl("http://in.linkedin.com/in/satyanadella?ref=123");
            assertEquals("https://www.linkedin.com/in/satyanadella/", normalized);
        }

        @Test
        void shouldReturnTrueForIsValid() {
            assertTrue(LinkedInUrlValidator.isValid("https://www.linkedin.com/in/satyanadella"));
        }
    }

    @Nested
    @DisplayName("Invalid URLs")
    class InvalidUrls {

        @ParameterizedTest(name = "Should reject non-profile LinkedIn URL: {0}")
        @ValueSource(strings = {
                "https://www.linkedin.com/company/google",
                "https://www.linkedin.com/school/stanford-university/",
                "https://www.linkedin.com/feed/",
                "https://www.linkedin.com/jobs/view/12345",
                "https://www.linkedin.com/in/",
                "https://www.linkedin.com/in",
                "https://www.linkedin.com/"
        })
        void shouldRejectNonProfileLinkedInUrls(String url) {
            assertThrows(InvalidProfileUrlException.class, () -> LinkedInUrlValidator.extractVanityName(url));
            assertFalse(LinkedInUrlValidator.isValid(url));
        }

        @ParameterizedTest(name = "Should reject non-LinkedIn domain: {0}")
        @ValueSource(strings = {
                "https://github.com/satyanadella",
                "https://google.com/in/satyanadella",
                "https://evil-linkedin.com/in/satyanadella",
                "https://fake-linkedin.org/in/satyanadella"
        })
        void shouldRejectNonLinkedInDomains(String url) {
            assertThrows(InvalidProfileUrlException.class, () -> LinkedInUrlValidator.extractVanityName(url));
            assertFalse(LinkedInUrlValidator.isValid(url));
        }

        @ParameterizedTest(name = "Should reject malformed or blank inputs: {0}")
        @ValueSource(strings = {
                "",
                "   ",
                "not-a-url",
                "ftp://www.linkedin.com/in/satyanadella",
                "javascript:alert(1)"
        })
        void shouldRejectMalformedInputs(String input) {
            assertThrows(InvalidProfileUrlException.class, () -> LinkedInUrlValidator.extractVanityName(input));
            assertFalse(LinkedInUrlValidator.isValid(input));
        }

        @Test
        void shouldRejectNullUrl() {
            assertThrows(InvalidProfileUrlException.class, () -> LinkedInUrlValidator.extractVanityName(null));
            assertFalse(LinkedInUrlValidator.isValid(null));
        }
    }
}
