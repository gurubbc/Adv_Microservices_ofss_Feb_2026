package com.ofss.orderservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Order Service — a Eureka client microservice.
 *
 * When this application starts, the Eureka client (configured in application.yml)
 * automatically registers this service with the Eureka server at:
 *   http://localhost:8761/eureka/
 *
 * Other services can then discover and call this service by its logical name
 * "order-service" rather than a hard-coded host:port.
 */
@SpringBootApplication
public class OrderServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderServiceApplication.class, args);
    }
}
