package com.example.linkedinapi.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record LanguageDto(
    String name,
    String proficiency
) {}
