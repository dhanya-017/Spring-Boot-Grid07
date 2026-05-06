package com.assignment.apigateway.controller;

import com.assignment.apigateway.dto.CreatePostRequest;
import com.assignment.apigateway.dto.LikePostRequest;
import com.assignment.apigateway.entity.Post;
import com.assignment.apigateway.service.PostService;
import com.assignment.apigateway.service.RedisGuardrailsService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/posts")
public class PostController {
    
    private final PostService postService;
    private final RedisGuardrailsService redisGuardrailsService;
    
    public PostController(PostService postService, RedisGuardrailsService redisGuardrailsService) {
        this.postService = postService;
        this.redisGuardrailsService = redisGuardrailsService;
    }
    
    @PostMapping
    public ResponseEntity<Post> createPost(@Valid @RequestBody CreatePostRequest request) {
        Post post = postService.createPost(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(post);
    }
    
    @GetMapping("/{postId}")
    public ResponseEntity<Post> getPost(@PathVariable Long postId) {
        return postService.getPost(postId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
    
    @PostMapping("/{postId}/like")
    public ResponseEntity<Map<String, String>> likePost(
            @PathVariable Long postId,
            @Valid @RequestBody LikePostRequest request) {
        try {
            postService.likePost(postId, request.getUserId());
            return ResponseEntity.ok(Map.of("message", "Post liked successfully"));
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }
    
    @GetMapping("/{postId}/virality")
    public ResponseEntity<Map<String, Long>> getViralityScore(@PathVariable Long postId) {
        Long score = redisGuardrailsService.getViralityScore(postId);
        return ResponseEntity.ok(Map.of("viralityScore", score));
    }
}
