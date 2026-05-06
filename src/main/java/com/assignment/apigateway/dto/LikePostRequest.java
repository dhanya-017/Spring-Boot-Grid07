package com.assignment.apigateway.dto;

import jakarta.validation.constraints.NotNull;

public class LikePostRequest {
    
    @NotNull(message = "User ID is required")
    private Long userId;
    
    public LikePostRequest() {}
    
    public LikePostRequest(Long userId) {
        this.userId = userId;
    }
    
    public Long getUserId() {
        return userId;
    }
    
    public void setUserId(Long userId) {
        this.userId = userId;
    }
}
