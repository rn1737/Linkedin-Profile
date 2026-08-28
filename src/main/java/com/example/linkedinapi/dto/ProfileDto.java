package com.example.linkedinapi.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ProfileDto(
    String url,
    String name,
    String firstName,
    String lastName,
    String headline,
    String location,
    String about,
    String profileImage,
    String backgroundImage,
    String currentPosition,
    List<ExperienceDto> experience,
    List<EducationDto> education,
    List<SkillDto> skills,
    List<CertificationDto> certifications,
    List<LanguageDto> languages
) {}
