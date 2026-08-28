package com.example.linkedinapi.mapper;

import com.example.linkedinapi.dto.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class LinkedInProfileMapper {

    private static final Logger log = LoggerFactory.getLogger(LinkedInProfileMapper.class);
    private static final Pattern CODE_TAG_PATTERN = Pattern.compile(
            "<code[^>]*>\\s*(\\{.*?\\})\\s*</code>",
            Pattern.DOTALL
    );

    private final ObjectMapper objectMapper;

    public LinkedInProfileMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Maps raw LinkedIn response content (JSON or HTML with embedded JSON) into a structured ProfileDto.
     *
     * @param rawContent the response body from LinkedIn
     * @param profileUrl the canonical profile URL
     * @param vanityName the extracted vanity username
     * @return populated ProfileDto
     */
    public ProfileDto mapToProfileDto(String rawContent, String profileUrl, String vanityName) {
        if (rawContent == null || rawContent.isBlank()) {
            return buildFallbackProfile(profileUrl, vanityName);
        }

        String trimmed = rawContent.trim();

        // If response is HTML, attempt to extract embedded JSON from <code> tags
        if (trimmed.startsWith("<!DOCTYPE") || trimmed.startsWith("<html") || trimmed.contains("<code")) {
            ProfileDto profileFromHtml = parseEmbeddedHtmlJson(trimmed, profileUrl, vanityName);
            if (profileFromHtml != null && profileFromHtml.name() != null && !profileFromHtml.name().isBlank()) {
                return profileFromHtml;
            }
        }

        try {
            JsonNode rootNode = objectMapper.readTree(trimmed);
            return mapJsonNodeToProfileDto(rootNode, profileUrl, vanityName);
        } catch (Exception e) {
            log.warn("Failed to parse JSON response for vanity '{}': {}", vanityName, e.getMessage());
            return buildFallbackProfile(profileUrl, vanityName);
        }
    }

    /**
     * Inspects a JsonNode and parses either a Dash normalized format or a ProfileView format.
     */
    public ProfileDto mapJsonNodeToProfileDto(JsonNode rootNode, String profileUrl, String vanityName) {
        if (rootNode == null || rootNode.isEmpty()) {
            return buildFallbackProfile(profileUrl, vanityName);
        }

        // Check for Dash format (contains "included" array)
        if (rootNode.has("included") && rootNode.get("included").isArray()) {
            return parseDashFormat(rootNode, profileUrl, vanityName);
        }

        // Check for direct elements/data wrapper
        if (rootNode.has("data") && rootNode.get("data").has("included")) {
            return parseDashFormat(rootNode.get("data"), profileUrl, vanityName);
        }

        // Check for ProfileView format (contains "profile" or "positionView")
        if (rootNode.has("profile") || rootNode.has("positionView")) {
            return parseProfileViewFormat(rootNode, profileUrl, vanityName);
        }

        // Generic fallback: scan root directly
        return parseProfileViewFormat(rootNode, profileUrl, vanityName);
    }

    private ProfileDto parseDashFormat(JsonNode rootNode, String profileUrl, String vanityName) {
        JsonNode included = rootNode.get("included");

        JsonNode profileNode = null;
        List<ExperienceDto> experiences = new ArrayList<>();
        List<EducationDto> educations = new ArrayList<>();
        List<SkillDto> skills = new ArrayList<>();
        List<CertificationDto> certifications = new ArrayList<>();
        List<LanguageDto> languages = new ArrayList<>();

        for (JsonNode entity : included) {
            String type = entity.path("$type").asText("");

            if (type.contains("identity.profile.Profile") && !type.contains("MiniProfile") && !type.contains("GeoLocation") && !type.contains("Location")) {
                // Match vanityName if present, or take the primary profile node
                String publicId = entity.path("publicIdentifier").asText("");
                if (profileNode == null || publicId.equalsIgnoreCase(vanityName)) {
                    profileNode = entity;
                }
            } else if (type.contains("identity.profile.Position")) {
                ExperienceDto exp = parseDashPosition(entity);
                if (exp != null) experiences.add(exp);
            } else if (type.contains("identity.profile.Education")) {
                EducationDto edu = parseDashEducation(entity);
                if (edu != null) educations.add(edu);
            } else if (type.contains("identity.profile.Skill")) {
                SkillDto skill = parseDashSkill(entity);
                if (skill != null) skills.add(skill);
            } else if (type.contains("identity.profile.Certification")) {
                CertificationDto cert = parseDashCertification(entity);
                if (cert != null) certifications.add(cert);
            } else if (type.contains("identity.profile.Language")) {
                LanguageDto lang = parseDashLanguage(entity);
                if (lang != null) languages.add(lang);
            }
        }

        // Extract fields from profileNode
        String firstName = null;
        String lastName = null;
        String headline = null;
        String location = null;
        String about = null;
        String profileImage = null;
        String backgroundImage = null;

        if (profileNode != null) {
            firstName = getTextOrNull(profileNode, "firstName");
            lastName = getTextOrNull(profileNode, "lastName");
            headline = getTextOrNull(profileNode, "headline");
            location = getTextOrNull(profileNode, "locationName");
            about = getTextOrNull(profileNode, "summary");

            // Profile Picture
            profileImage = extractVectorImageUrl(profileNode.path("profilePicture").path("displayImageReference").path("vectorImage"));
            if (profileImage == null) {
                profileImage = extractVectorImageUrl(profileNode.path("picture"));
            }

            // Background Picture
            backgroundImage = extractVectorImageUrl(profileNode.path("backgroundPicture").path("displayImageReference").path("vectorImage"));
            if (backgroundImage == null) {
                backgroundImage = extractVectorImageUrl(profileNode.path("backgroundImage"));
            }
        }

        String fullName = buildFullName(firstName, lastName);
        String currentPosition = determineCurrentPosition(headline, experiences);

        return new ProfileDto(
                profileUrl,
                fullName,
                firstName,
                lastName,
                headline,
                location,
                about,
                profileImage,
                backgroundImage,
                currentPosition,
                experiences,
                educations,
                skills,
                certifications,
                languages
        );
    }

    private ProfileDto parseProfileViewFormat(JsonNode rootNode, String profileUrl, String vanityName) {
        JsonNode profileNode = rootNode.path("profile");
        if (profileNode.isMissingNode() || profileNode.isNull()) {
            profileNode = rootNode;
        }

        String firstName = getTextOrNull(profileNode, "firstName");
        String lastName = getTextOrNull(profileNode, "lastName");
        String headline = getTextOrNull(profileNode, "headline");
        String location = getTextOrNull(profileNode, "locationName");
        if (location == null) {
            location = getTextOrNull(profileNode, "geoCountryName");
        }
        String about = getTextOrNull(profileNode, "summary");

        // Images from miniProfile or direct profile
        JsonNode miniProfile = profileNode.path("miniProfile");
        String profileImage = extractVectorImageUrl(miniProfile.path("picture"));
        if (profileImage == null) {
            profileImage = extractVectorImageUrl(profileNode.path("picture"));
        }
        String backgroundImage = extractVectorImageUrl(miniProfile.path("backgroundImage"));
        if (backgroundImage == null) {
            backgroundImage = extractVectorImageUrl(profileNode.path("backgroundImage"));
        }

        // Experiences
        List<ExperienceDto> experiences = new ArrayList<>();
        JsonNode positionElements = rootNode.path("positionView").path("elements");
        if (positionElements.isArray()) {
            for (JsonNode pos : positionElements) {
                ExperienceDto exp = parsePositionViewElement(pos);
                if (exp != null) experiences.add(exp);
            }
        }

        // Educations
        List<EducationDto> educations = new ArrayList<>();
        JsonNode eduElements = rootNode.path("educationView").path("elements");
        if (eduElements.isArray()) {
            for (JsonNode edu : eduElements) {
                EducationDto educationDto = parseEducationViewElement(edu);
                if (educationDto != null) educations.add(educationDto);
            }
        }

        // Skills
        List<SkillDto> skills = new ArrayList<>();
        JsonNode skillElements = rootNode.path("skillView").path("elements");
        if (skillElements.isArray()) {
            for (JsonNode skill : skillElements) {
                String name = getTextOrNull(skill, "name");
                if (name != null && !name.isBlank()) {
                    skills.add(new SkillDto(name));
                }
            }
        }

        // Certifications
        List<CertificationDto> certifications = new ArrayList<>();
        JsonNode certElements = rootNode.path("certificationView").path("elements");
        if (certElements.isArray()) {
            for (JsonNode cert : certElements) {
                CertificationDto certDto = parseCertificationViewElement(cert);
                if (certDto != null) certifications.add(certDto);
            }
        }

        // Languages
        List<LanguageDto> languages = new ArrayList<>();
        JsonNode langElements = rootNode.path("languageView").path("elements");
        if (langElements.isArray()) {
            for (JsonNode lang : langElements) {
                String name = getTextOrNull(lang, "name");
                String proficiency = getTextOrNull(lang, "proficiency");
                if (name != null && !name.isBlank()) {
                    languages.add(new LanguageDto(name, proficiency));
                }
            }
        }

        String fullName = buildFullName(firstName, lastName);
        String currentPosition = determineCurrentPosition(headline, experiences);

        return new ProfileDto(
                profileUrl,
                fullName,
                firstName,
                lastName,
                headline,
                location,
                about,
                profileImage,
                backgroundImage,
                currentPosition,
                experiences,
                educations,
                skills,
                certifications,
                languages
        );
    }

    private ExperienceDto parseDashPosition(JsonNode node) {
        String title = getTextOrNull(node, "title");
        String company = getTextOrNull(node, "companyName");
        if (company == null) {
            company = getTextOrNull(node.path("company"), "name");
        }
        String location = getTextOrNull(node, "locationName");
        String description = getTextOrNull(node, "description");

        JsonNode dateRange = node.path("dateRange");
        String startDate = formatDashDate(dateRange.path("start"));
        String endDate = formatDashDate(dateRange.path("end"));
        if (endDate == null && startDate != null) {
            endDate = "Present";
        }

        if (title == null && company == null) return null;
        return new ExperienceDto(title, company, location, startDate, endDate, description);
    }

    private EducationDto parseDashEducation(JsonNode node) {
        String school = getTextOrNull(node, "schoolName");
        String degree = getTextOrNull(node, "degreeName");
        String fieldOfStudy = getTextOrNull(node, "fieldOfStudy");
        String description = getTextOrNull(node, "description");

        JsonNode dateRange = node.path("dateRange");
        String startDate = formatDashDate(dateRange.path("start"));
        String endDate = formatDashDate(dateRange.path("end"));

        if (school == null && degree == null) return null;
        return new EducationDto(school, degree, fieldOfStudy, startDate, endDate, description);
    }

    private SkillDto parseDashSkill(JsonNode node) {
        String name = getTextOrNull(node, "name");
        return (name != null && !name.isBlank()) ? new SkillDto(name) : null;
    }

    private CertificationDto parseDashCertification(JsonNode node) {
        String name = getTextOrNull(node, "name");
        String authority = getTextOrNull(node, "authority");
        if (authority == null) {
            authority = getTextOrNull(node, "issuingAuthority");
        }
        String licenseNumber = getTextOrNull(node, "licenseNumber");
        String url = getTextOrNull(node, "url");

        JsonNode dateRange = node.path("dateRange");
        String startDate = formatDashDate(dateRange.path("start"));
        String endDate = formatDashDate(dateRange.path("end"));

        if (name == null) return null;
        return new CertificationDto(name, authority, licenseNumber, url, startDate, endDate);
    }

    private LanguageDto parseDashLanguage(JsonNode node) {
        String name = getTextOrNull(node, "name");
        String proficiency = getTextOrNull(node, "proficiency");
        return (name != null && !name.isBlank()) ? new LanguageDto(name, proficiency) : null;
    }

    private ExperienceDto parsePositionViewElement(JsonNode node) {
        String title = getTextOrNull(node, "title");
        String company = getTextOrNull(node, "companyName");
        String location = getTextOrNull(node, "locationName");
        String description = getTextOrNull(node, "description");

        JsonNode timePeriod = node.path("timePeriod");
        String startDate = formatDashDate(timePeriod.path("startDate"));
        String endDate = formatDashDate(timePeriod.path("endDate"));
        if (endDate == null && startDate != null) {
            endDate = "Present";
        }

        if (title == null && company == null) return null;
        return new ExperienceDto(title, company, location, startDate, endDate, description);
    }

    private EducationDto parseEducationViewElement(JsonNode node) {
        String school = getTextOrNull(node, "schoolName");
        String degree = getTextOrNull(node, "degreeName");
        String fieldOfStudy = getTextOrNull(node, "fieldOfStudy");
        String description = getTextOrNull(node, "notes");

        JsonNode timePeriod = node.path("timePeriod");
        String startDate = formatDashDate(timePeriod.path("startDate"));
        String endDate = formatDashDate(timePeriod.path("endDate"));

        if (school == null && degree == null) return null;
        return new EducationDto(school, degree, fieldOfStudy, startDate, endDate, description);
    }

    private CertificationDto parseCertificationViewElement(JsonNode node) {
        String name = getTextOrNull(node, "name");
        String authority = getTextOrNull(node, "authority");
        String licenseNumber = getTextOrNull(node, "licenseNumber");
        String url = getTextOrNull(node, "url");

        JsonNode timePeriod = node.path("timePeriod");
        String startDate = formatDashDate(timePeriod.path("startDate"));
        String endDate = formatDashDate(timePeriod.path("endDate"));

        if (name == null) return null;
        return new CertificationDto(name, authority, licenseNumber, url, startDate, endDate);
    }

    private String formatDashDate(JsonNode dateNode) {
        if (dateNode == null || dateNode.isMissingNode() || dateNode.isNull()) {
            return null;
        }

        int year = dateNode.path("year").asInt(0);
        int month = dateNode.path("month").asInt(0);

        if (year == 0) return null;
        if (month > 0 && month <= 12) {
            String[] months = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
            return months[month - 1] + " " + year;
        }
        return String.valueOf(year);
    }

    /**
     * Resolves LinkedIn vector image URLs by concatenating rootUrl and artifact path.
     */
    private String extractVectorImageUrl(JsonNode vectorImageNode) {
        if (vectorImageNode == null || vectorImageNode.isMissingNode() || vectorImageNode.isNull()) {
            return null;
        }

        String rootUrl = getTextOrNull(vectorImageNode, "rootUrl");
        JsonNode artifacts = vectorImageNode.path("artifacts");

        if (rootUrl != null && artifacts.isArray() && !artifacts.isEmpty()) {
            // Find highest resolution artifact or use the last one in the list
            JsonNode bestArtifact = artifacts.get(artifacts.size() - 1);
            String path = getTextOrNull(bestArtifact, "fileIdentifyingUrlPathSegment");
            if (path != null) {
                return rootUrl + path;
            }
        }

        // Direct URL fallback
        return getTextOrNull(vectorImageNode, "url");
    }

    private ProfileDto parseEmbeddedHtmlJson(String html, String profileUrl, String vanityName) {
        Matcher matcher = CODE_TAG_PATTERN.matcher(html);
        ProfileDto bestProfile = null;

        while (matcher.find()) {
            String jsonStr = matcher.group(1);
            try {
                JsonNode candidate = objectMapper.readTree(jsonStr);
                if (candidate.has("included") || candidate.has("data") || candidate.has("profile")) {
                    ProfileDto parsed = mapJsonNodeToProfileDto(candidate, profileUrl, vanityName);
                    if (parsed.name() != null && !parsed.name().isBlank()) {
                        bestProfile = parsed;
                        break;
                    }
                }
            } catch (Exception ignored) {
                // Try next code tag
            }
        }

        return bestProfile;
    }

    private String determineCurrentPosition(String headline, List<ExperienceDto> experiences) {
        if (experiences != null && !experiences.isEmpty()) {
            ExperienceDto first = experiences.get(0);
            if ("Present".equalsIgnoreCase(first.endDate()) || first.endDate() == null) {
                if (first.title() != null && first.company() != null) {
                    return first.title() + " at " + first.company();
                } else if (first.title() != null) {
                    return first.title();
                }
            }
        }
        return headline;
    }

    private String buildFullName(String firstName, String lastName) {
        if (firstName != null && lastName != null) {
            return firstName.trim() + " " + lastName.trim();
        } else if (firstName != null) {
            return firstName.trim();
        } else if (lastName != null) {
            return lastName.trim();
        }
        return null;
    }

    private String getTextOrNull(JsonNode node, String fieldName) {
        if (node == null || node.isMissingNode() || node.isNull()) return null;
        JsonNode val = node.get(fieldName);
        if (val == null || val.isNull() || val.isMissingNode()) return null;
        String text = val.asText().trim();
        return text.isEmpty() ? null : text;
    }

    private ProfileDto buildFallbackProfile(String profileUrl, String vanityName) {
        return new ProfileDto(
                profileUrl,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                Collections.emptyList(),
                Collections.emptyList(),
                Collections.emptyList(),
                Collections.emptyList(),
                Collections.emptyList()
        );
    }
}
