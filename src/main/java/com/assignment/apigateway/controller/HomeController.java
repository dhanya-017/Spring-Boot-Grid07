package com.assignment.apigateway.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HomeController {
    
    @GetMapping("/")
    public String home() {
        return "API Gateway Guardrails is running! 🚀\n\n" +
               "Available endpoints:\n" +
               "POST /api/posts - Create post\n" +
               "POST /api/posts/{id}/comments - Add comment\n" +
               "POST /api/posts/{id}/like - Like post\n" +
               "GET /api/posts/{id}/virality - Get virality score\n" +
               "GET /api/posts/{id}/comments - Get comments";
    }
}
