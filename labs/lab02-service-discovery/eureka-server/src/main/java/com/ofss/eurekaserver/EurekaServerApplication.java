package com.ofss.eurekaserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * Eureka Server — the service registry for our microservices ecosystem.
 *
 * @EnableEurekaServer activates the Eureka registry.
 * All services that depend on Eureka will register here at startup
 * and send periodic heartbeats to renew their registration.
 *
 * Dashboard is available at: http://localhost:8761
 */
@SpringBootApplication
@EnableEurekaServer
public class EurekaServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(EurekaServerApplication.class, args);
    }
}
