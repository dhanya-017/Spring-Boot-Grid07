package com.assignment.apigateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ApiGatewayGuardrailsApplication {
    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayGuardrailsApplication.class, args);
    }
}
