package com.example.linkedinapi.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
public class HealthController {

    @GetMapping({"/", "/health"})
    public ResponseEntity<Map<String, Object>> healthCheck() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "LinkedIn Profile REST API",
                "version", "1.0.0",
                "runtime", "Java 21 / Spring Boot 3.3.4",
                "timestamp", Instant.now().toString()
        ));
    }
}
