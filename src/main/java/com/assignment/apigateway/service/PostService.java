package com.assignment.apigateway.service;

import com.assignment.apigateway.dto.CreatePostRequest;
import com.assignment.apigateway.entity.Post;
import com.assignment.apigateway.entity.User;
import com.assignment.apigateway.entity.Bot;
import com.assignment.apigateway.repository.PostRepository;
import com.assignment.apigateway.repository.UserRepository;
import com.assignment.apigateway.repository.BotRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class PostService {
    
    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final BotRepository botRepository;
    private final RedisGuardrailsService redisGuardrailsService;
    
    public PostService(PostRepository postRepository, UserRepository userRepository, 
                      BotRepository botRepository, RedisGuardrailsService redisGuardrailsService) {
        this.postRepository = postRepository;
        this.userRepository = userRepository;
        this.botRepository = botRepository;
        this.redisGuardrailsService = redisGuardrailsService;
    }
    
    @Transactional
    public Post createPost(CreatePostRequest request) {
        // Validate author exists
        if (request.getAuthorType().equals("USER")) {
            Optional<User> user = userRepository.findById(request.getAuthorId());
            if (user.isEmpty()) {
                throw new IllegalArgumentException("User not found with ID: " + request.getAuthorId());
            }
        } else if (request.getAuthorType().equals("BOT")) {
            Optional<Bot> bot = botRepository.findById(request.getAuthorId());
            if (bot.isEmpty()) {
                throw new IllegalArgumentException("Bot not found with ID: " + request.getAuthorId());
            }
        } else {
            throw new IllegalArgumentException("Invalid author type: " + request.getAuthorType());
        }
        
        Post post = new Post();
        post.setAuthorId(request.getAuthorId());
        post.setAuthorType(Post.AuthorType.valueOf(request.getAuthorType()));
        post.setContent(request.getContent());
        
        return postRepository.save(post);
    }
    
    public Optional<Post> getPost(Long postId) {
        return postRepository.findById(postId);
    }
    
    public Optional<Post> getPostWithAuthor(Long postId) {
        return postRepository.findPostWithAuthor(postId);
    }
    
    @Transactional
    public void likePost(Long postId, Long userId) {
        // Check if user already liked the post
        if (redisGuardrailsService.hasUserLikedPost(postId, userId)) {
            throw new IllegalStateException("User has already liked this post");
        }
        
        // Verify post exists and belongs to a user (only user posts can be liked)
        Optional<Post> postOpt = postRepository.findUserPostById(postId);
        if (postOpt.isEmpty()) {
            throw new IllegalArgumentException("Post not found or does not belong to a user");
        }
        
        Post post = postOpt.get();
        
        // Set the like in Redis
        redisGuardrailsService.setUserLikedPost(postId, userId);
        
        // Update virality score (+20 for human like)
        redisGuardrailsService.incrementViralityScore(postId, 20);
    }
}
