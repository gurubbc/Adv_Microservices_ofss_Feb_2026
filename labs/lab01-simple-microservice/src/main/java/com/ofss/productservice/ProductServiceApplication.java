package com.ofss.productservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the Product Service microservice.
 *
 * This service exposes a RESTful API for managing products.
 * It demonstrates the basic building blocks of a Spring Boot microservice:
 *  - REST controller with CRUD operations
 *  - Service layer with in-memory storage
 *  - Actuator endpoints for health/metrics
 */
@SpringBootApplication
public class ProductServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProductServiceApplication.class, args);
    }
}
