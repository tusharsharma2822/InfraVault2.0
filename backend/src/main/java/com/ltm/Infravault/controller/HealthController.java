package com.ltm.Infravault.controller;

import com.ltm.Infravault.dto.ApiResponse;
import com.ltm.Infravault.service.*;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/health")
public class HealthController {
    private final HealthService healthService;

    public HealthController(HealthService healthService){
        this.healthService = healthService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> getHealth() {
        Map<String, Object> health = healthService.getHealthStatus();

        boolean healthy = "UP".equals(health.get("status"));

        if(!healthy){
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(ApiResponse.failure(
                            "Infravault is experiencing service issues",
                            health
                    ));
        }

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Infravault backend is running!",
                        health
                )
        );
    }
}