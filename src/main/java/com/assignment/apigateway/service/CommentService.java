package com.assignment.apigateway.service;

import com.assignment.apigateway.dto.CreateCommentRequest;
import com.assignment.apigateway.entity.Comment;
import com.assignment.apigateway.entity.Post;
import com.assignment.apigateway.entity.User;
import com.assignment.apigateway.entity.Bot;
import com.assignment.apigateway.repository.CommentRepository;
import com.assignment.apigateway.repository.PostRepository;
import com.assignment.apigateway.repository.UserRepository;
import com.assignment.apigateway.repository.BotRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class CommentService {
    
    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final BotRepository botRepository;
    private final RedisGuardrailsService redisGuardrailsService;
    private final NotificationService notificationService;
    
    public CommentService(CommentRepository commentRepository, PostRepository postRepository,
                         UserRepository userRepository, BotRepository botRepository,
                         RedisGuardrailsService redisGuardrailsService, 
                         NotificationService notificationService) {
        this.commentRepository = commentRepository;
        this.postRepository = postRepository;
        this.userRepository = userRepository;
        this.botRepository = botRepository;
        this.redisGuardrailsService = redisGuardrailsService;
        this.notificationService = notificationService;
    }
    
    @Transactional
    public Comment createComment(Long postId, CreateCommentRequest request) {
        // Validate post exists
        Optional<Post> postOpt = postRepository.findById(postId);
        if (postOpt.isEmpty()) {
            throw new IllegalArgumentException("Post not found with ID: " + postId);
        }
        
        Post post = postOpt.get();
        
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
        
        // Calculate depth level
        Integer depthLevel = 1;
        if (request.getParentCommentId() != null) {
            Optional<Comment> parentCommentOpt = commentRepository.findById(request.getParentCommentId());
            if (parentCommentOpt.isEmpty()) {
                throw new IllegalArgumentException("Parent comment not found with ID: " + request.getParentCommentId());
            }
            depthLevel = parentCommentOpt.get().getDepthLevel() + 1;
        }
        
        // Apply guardrails for bot comments
        if (request.getAuthorType().equals("BOT")) {
            // Check horizontal cap (max 100 bot replies per post)
            if (!redisGuardrailsService.canBotReplyToPost(postId)) {
                throw new IllegalStateException("Bot reply limit exceeded for this post (429 Too Many Requests)");
            }
            
            // Check vertical cap (max 20 levels deep)
            if (!redisGuardrailsService.isCommentDepthValid(depthLevel)) {
                throw new IllegalStateException("Comment thread depth limit exceeded");
            }
            
            // Check cooldown cap (bot cannot interact with same human more than once per 10 minutes)
            if (post.getAuthorType() == Post.AuthorType.USER) {
                Long botId = request.getAuthorId();
                Long humanId = post.getAuthorId();
                
                if (redisGuardrailsService.isBotOnCooldown(botId, humanId)) {
                    throw new IllegalStateException("Bot is on cooldown for this user");
                }
                
                // Set cooldown after successful check
                redisGuardrailsService.setBotCooldown(botId, humanId);
                
                // Handle notifications
                Optional<Bot> botOpt = botRepository.findById(botId);
                if (botOpt.isPresent()) {
                    notificationService.handleBotInteraction(humanId, botOpt.get().getName(), "replied to");
                }
            }
            
            // Update virality score (+1 for bot reply)
            redisGuardrailsService.incrementViralityScore(postId, 1);
        } else {
            // Update virality score (+50 for human comment)
            redisGuardrailsService.incrementViralityScore(postId, 50);
        }
        
        // Create and save the comment
        Comment comment = new Comment();
        comment.setPostId(postId);
        comment.setAuthorId(request.getAuthorId());
        comment.setAuthorType(Comment.AuthorType.valueOf(request.getAuthorType()));
        comment.setContent(request.getContent());
        comment.setDepthLevel(depthLevel);
        comment.setParentCommentId(request.getParentCommentId());
        
        return commentRepository.save(comment);
    }
    
    public java.util.List<Comment> getCommentsByPost(Long postId) {
        return commentRepository.findByPostIdOrderByCreatedAtAsc(postId);
    }
}
