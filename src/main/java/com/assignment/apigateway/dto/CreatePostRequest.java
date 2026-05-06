package com.assignment.apigateway.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class CreatePostRequest {
    
    @NotNull(message = "Author ID is required")
    private Long authorId;
    
    @NotBlank(message = "Author type is required")
    private String authorType; // "USER" or "BOT"
    
    @NotBlank(message = "Content is required")
    private String content;
    
    public CreatePostRequest() {}
    
    public CreatePostRequest(Long authorId, String authorType, String content) {
        this.authorId = authorId;
        this.authorType = authorType;
        this.content = content;
    }
    
    public Long getAuthorId() {
        return authorId;
    }
    
    public void setAuthorId(Long authorId) {
        this.authorId = authorId;
    }
    
    public String getAuthorType() {
        return authorType;
    }
    
    public void setAuthorType(String authorType) {
        this.authorType = authorType;
    }
    
    public String getContent() {
        return content;
    }
    
    public void setContent(String content) {
        this.content = content;
    }
}
