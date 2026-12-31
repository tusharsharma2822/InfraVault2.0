package com.ltm.Infravault.service;

import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class HealthService {

    private static final Logger logger =
            LoggerFactory.getLogger(HealthService.class);

    private final MongoTemplate mongoTemplate;

    @Value("${spring.application.name}")
    private String applicationName;

    @Value("${infravault.application.version}")
    private String applicationVersion;

    public HealthService(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    public Map<String, Object> getHealthStatus() {

        boolean databaseConnected = checkDatabaseConnection();

        Map<String, Object> health = new LinkedHashMap<>();

        health.put("application", applicationName);
        health.put("version", applicationVersion);

        health.put(
                "status",
                databaseConnected ? "UP" : "DEGRADED"
        );

        health.put(
                "database",
                databaseConnected ? "CONNECTED" : "DISCONNECTED"
        );

        return health;
    }

    private boolean checkDatabaseConnection() {

        try {

            Document result = mongoTemplate.executeCommand(
                    new Document("ping", 1)
            );

            Object status = result.get("ok");

            return status instanceof Number number
                    && number.doubleValue() == 1.0;

        } catch (Exception exception) {

            logger.warn("MongoDB health check failed", exception);

            return false;
        }
    }
}