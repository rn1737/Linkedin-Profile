package com.example.linkedinapi.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ExperienceDto(
    String title,
    String company,
    String location,
    String startDate,
    String endDate,
    String description
) {}
