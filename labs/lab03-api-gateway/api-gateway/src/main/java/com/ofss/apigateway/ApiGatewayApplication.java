package com.ofss.apigateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API Gateway — single entry point for all client requests.
 *
 * Spring Cloud Gateway is built on Project Reactor and Netty
 * (non-blocking, reactive). It handles:
 *  - Routing: forward requests to the correct downstream service
 *  - Filtering: add/modify headers, rate limit, authenticate
 *  - Load balancing: distribute traffic across service instances
 *  - Circuit breaking: fail fast when a service is unhealthy
 *
 * All routing rules are defined in application.yml.
 */
@SpringBootApplication
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
