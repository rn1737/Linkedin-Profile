package com.example.linkedinapi.mapper;

import com.example.linkedinapi.dto.ProfileDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("LinkedInProfileMapper Tests")
class LinkedInProfileMapperTest {

    private LinkedInProfileMapper mapper;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        mapper = new LinkedInProfileMapper(objectMapper);
    }

    private String loadFixture(String path) throws Exception {
        try (InputStream is = getClass().getResourceAsStream(path)) {
            assertNotNull(is, "Fixture file not found: " + path);
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    @DisplayName("Should successfully map Voyager Dash normalized response to ProfileDto")
    void shouldMapDashProfileCorrectly() throws Exception {
        String json = loadFixture("/fixtures/dash-profile-response.json");
        String url = "https://www.linkedin.com/in/satyanadella/";
        String vanity = "satyanadella";

        ProfileDto profile = mapper.mapToProfileDto(json, url, vanity);

        assertNotNull(profile);
        assertEquals(url, profile.url());
        assertEquals("Satya Nadella", profile.name());
        assertEquals("Satya", profile.firstName());
        assertEquals("Nadella", profile.lastName());
        assertEquals("Chairman and CEO at Microsoft", profile.headline());
        assertEquals("Greater Seattle Area", profile.location());
        assertEquals("Satya Nadella is Chairman and Chief Executive Officer of Microsoft.", profile.about());

        // Images
        assertNotNull(profile.profileImage());
        assertTrue(profile.profileImage().startsWith("https://media.licdn.com/dms/image/v2/D5603AQ/"));
        assertTrue(profile.profileImage().contains("profile-displayphoto-shrink_800_800"));

        assertNotNull(profile.backgroundImage());
        assertTrue(profile.backgroundImage().contains("profile-displaybackgroundimage-shrink_1000_500"));

        // Current position
        assertEquals("Chairman and CEO at Microsoft", profile.currentPosition());

        // Experience
        assertNotNull(profile.experience());
        assertEquals(2, profile.experience().size());
        assertEquals("Chairman and CEO", profile.experience().get(0).title());
        assertEquals("Microsoft", profile.experience().get(0).company());
        assertEquals("Feb 2014", profile.experience().get(0).startDate());
        assertEquals("Present", profile.experience().get(0).endDate());

        assertEquals("Executive Vice President, Cloud and Enterprise", profile.experience().get(1).title());
        assertEquals("Feb 2014", profile.experience().get(1).endDate());

        // Education
        assertNotNull(profile.education());
        assertEquals(2, profile.education().size());
        assertEquals("The University of Chicago Booth School of Business", profile.education().get(0).school());
        assertEquals("Master of Business Administration (MBA)", profile.education().get(0).degree());

        // Skills
        assertNotNull(profile.skills());
        assertEquals(3, profile.skills().size());
        assertEquals("Cloud Computing", profile.skills().get(0).name());
        assertEquals("Enterprise Software", profile.skills().get(1).name());
        assertEquals("Strategic Leadership", profile.skills().get(2).name());

        // Certifications
        assertNotNull(profile.certifications());
        assertEquals(1, profile.certifications().size());
        assertEquals("Certified Cloud Architect", profile.certifications().get(0).name());
        assertEquals("Microsoft Learn", profile.certifications().get(0).authority());
        assertEquals("MS-998877", profile.certifications().get(0).licenseNumber());

        // Languages
        assertNotNull(profile.languages());
        assertEquals(2, profile.languages().size());
        assertEquals("English", profile.languages().get(0).name());
        assertEquals("Telugu", profile.languages().get(1).name());
    }

    @Test
    @DisplayName("Should successfully map Voyager ProfileView response to ProfileDto")
    void shouldMapProfileViewResponseCorrectly() throws Exception {
        String json = loadFixture("/fixtures/profile-view-response.json");
        String url = "https://www.linkedin.com/in/sundarpichai/";
        String vanity = "sundarpichai";

        ProfileDto profile = mapper.mapToProfileDto(json, url, vanity);

        assertNotNull(profile);
        assertEquals(url, profile.url());
        assertEquals("Sundar Pichai", profile.name());
        assertEquals("Sundar", profile.firstName());
        assertEquals("Pichai", profile.lastName());
        assertEquals("CEO at Google and Alphabet", profile.headline());
        assertEquals("San Francisco Bay Area", profile.location());
        assertEquals("Sundar Pichai is the CEO of Alphabet and its subsidiary Google.", profile.about());

        // Profile Image
        assertNotNull(profile.profileImage());
        assertTrue(profile.profileImage().contains("sundar-pic-800.jpg"));

        // Experience
        assertNotNull(profile.experience());
        assertEquals(1, profile.experience().size());
        assertEquals("CEO", profile.experience().get(0).title());
        assertEquals("Google", profile.experience().get(0).company());
        assertEquals("Aug 2015", profile.experience().get(0).startDate());

        // Education
        assertNotNull(profile.education());
        assertEquals(1, profile.education().size());
        assertEquals("Stanford University", profile.education().get(0).school());

        // Skills
        assertNotNull(profile.skills());
        assertEquals(2, profile.skills().size());
        assertEquals("Product Management", profile.skills().get(0).name());

        // Certifications
        assertNotNull(profile.certifications());
        assertEquals(1, profile.certifications().size());
        assertEquals("Executive Leadership", profile.certifications().get(0).name());

        // Languages
        assertNotNull(profile.languages());
        assertEquals(2, profile.languages().size());
        assertEquals("English", profile.languages().get(0).name());
        assertEquals("Tamil", profile.languages().get(1).name());
    }

    @Test
    @DisplayName("Should handle missing or empty fields gracefully without errors or fake data")
    void shouldHandleMissingOrEmptyFieldsGracefully() {
        String emptyJson = "{}";
        String url = "https://www.linkedin.com/in/empty/";
        String vanity = "empty";

        ProfileDto profile = mapper.mapToProfileDto(emptyJson, url, vanity);

        assertNotNull(profile);
        assertEquals(url, profile.url());
        assertNull(profile.name());
        assertNull(profile.firstName());
        assertNull(profile.headline());
        assertNotNull(profile.experience());
        assertTrue(profile.experience().isEmpty());
        assertNotNull(profile.education());
        assertTrue(profile.education().isEmpty());
        assertNotNull(profile.skills());
        assertTrue(profile.skills().isEmpty());
    }

    @Test
    @DisplayName("Should handle malformed JSON text safely")
    void shouldHandleMalformedJsonGracefully() {
        String malformed = "{ this is not valid json }";
        String url = "https://www.linkedin.com/in/test/";
        String vanity = "test";

        ProfileDto profile = mapper.mapToProfileDto(malformed, url, vanity);

        assertNotNull(profile);
        assertEquals(url, profile.url());
        assertNull(profile.name());
    }
}
