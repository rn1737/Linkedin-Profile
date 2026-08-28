package com.example.linkedinapi.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record EducationDto(
    String school,
    String degree,
    String fieldOfStudy,
    String startDate,
    String endDate,
    String description
) {}
