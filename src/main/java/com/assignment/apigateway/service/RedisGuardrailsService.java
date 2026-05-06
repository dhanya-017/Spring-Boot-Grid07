package com.assignment.apigateway.service;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Service
public class RedisGuardrailsService {
    
    private final RedisTemplate<String, String> redisTemplate;
    
    private static final String VIRALITY_SCORE_KEY = "post:%d:virality_score";
    private static final String BOT_COUNT_KEY = "post:%d:bot_count";
    private static final String COOLDOWN_KEY = "cooldown:bot_%d:human_%d";
    private static final String NOTIFICATION_COOLDOWN_KEY = "notif_cooldown:user_%d";
    private static final String PENDING_NOTIFICATIONS_KEY = "user:%d:pending_notifs";
    private static final String LIKE_KEY = "post:%d:user_%d:liked";
    
    private static final int HORIZONTAL_BOT_CAP = 100;
    private static final int VERTICAL_DEPTH_CAP = 20;
    private static final Duration COOLDOWN_DURATION = Duration.ofMinutes(10);
    private static final Duration NOTIFICATION_COOLDOWN = Duration.ofMinutes(15);
    
    public RedisGuardrailsService(RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }
    
    // Virality Score Operations
    public void incrementViralityScore(Long postId, int points) {
        String key = String.format(VIRALITY_SCORE_KEY, postId);
        redisTemplate.opsForValue().increment(key, points);
        redisTemplate.expire(key, Duration.ofDays(30));
    }
    
    public Long getViralityScore(Long postId) {
        String key = String.format(VIRALITY_SCORE_KEY, postId);
        String score = redisTemplate.opsForValue().get(key);
        return score != null ? Long.parseLong(score) : 0L;
    }
    
    // Atomic Lock Operations
    public boolean canBotReplyToPost(Long postId) {
        String key = String.format(BOT_COUNT_KEY, postId);
        Long currentCount = redisTemplate.opsForValue().increment(key);
        
        if (currentCount > HORIZONTAL_BOT_CAP) {
            // Rollback the increment since we exceeded the cap
            redisTemplate.opsForValue().increment(key, -1);
            return false;
        }
        
        redisTemplate.expire(key, Duration.ofDays(30));
        return true;
    }
    
    public boolean isCommentDepthValid(Integer depthLevel) {
        return depthLevel <= VERTICAL_DEPTH_CAP;
    }
    
    public boolean isBotOnCooldown(Long botId, Long humanId) {
        String key = String.format(COOLDOWN_KEY, botId, humanId);
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }
    
    public void setBotCooldown(Long botId, Long humanId) {
        String key = String.format(COOLDOWN_KEY, botId, humanId);
        redisTemplate.opsForValue().set(key, "1", COOLDOWN_DURATION);
    }
    
    // Notification Operations
    public boolean canSendImmediateNotification(Long userId) {
        String key = String.format(NOTIFICATION_COOLDOWN_KEY, userId);
        return !Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }
    
    public void setNotificationCooldown(Long userId) {
        String key = String.format(NOTIFICATION_COOLDOWN_KEY, userId);
        redisTemplate.opsForValue().set(key, "1", NOTIFICATION_COOLDOWN);
    }
    
    public void addPendingNotification(Long userId, String notification) {
        String key = String.format(PENDING_NOTIFICATIONS_KEY, userId);
        redisTemplate.opsForList().rightPush(key, notification);
        redisTemplate.expire(key, NOTIFICATION_COOLDOWN.plus(Duration.ofHours(1)));
    }
    
    public List<String> getPendingNotifications(Long userId) {
        String key = String.format(PENDING_NOTIFICATIONS_KEY, userId);
        return redisTemplate.opsForList().range(key, 0, -1);
    }
    
    public void clearPendingNotifications(Long userId) {
        String key = String.format(PENDING_NOTIFICATIONS_KEY, userId);
        redisTemplate.delete(key);
    }
    
    // Like Operations
    public boolean hasUserLikedPost(Long postId, Long userId) {
        String key = String.format(LIKE_KEY, postId, userId);
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }
    
    public void setUserLikedPost(Long postId, Long userId) {
        String key = String.format(LIKE_KEY, postId, userId);
        redisTemplate.opsForValue().set(key, "1", Duration.ofDays(30));
    }
    
    // Utility method for testing - get all users with pending notifications
    public Set<String> getUsersWithPendingNotifications() {
        return redisTemplate.keys("user:*:pending_notifs");
    }
}
