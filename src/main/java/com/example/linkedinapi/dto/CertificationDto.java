package com.example.linkedinapi.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record CertificationDto(
    String name,
    String authority,
    String licenseNumber,
    String url,
    String startDate,
    String endDate
) {}
