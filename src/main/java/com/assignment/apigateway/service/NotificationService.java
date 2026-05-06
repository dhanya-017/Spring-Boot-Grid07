package com.assignment.apigateway.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class NotificationService {
    
    private static final Logger logger = LoggerFactory.getLogger(NotificationService.class);
    
    private final RedisGuardrailsService redisGuardrailsService;
    
    public NotificationService(RedisGuardrailsService redisGuardrailsService) {
        this.redisGuardrailsService = redisGuardrailsService;
    }
    
    public void handleBotInteraction(Long userId, String botName, String interactionType) {
        String notification = String.format("Bot %s %s your post", botName, interactionType);
        
        if (redisGuardrailsService.canSendImmediateNotification(userId)) {
            logger.info("Push Notification Sent to User {}: {}", userId, notification);
            redisGuardrailsService.setNotificationCooldown(userId);
        } else {
            redisGuardrailsService.addPendingNotification(userId, notification);
            logger.debug("Added pending notification for user {}: {}", userId, notification);
        }
    }
    
    @Scheduled(fixedRate = 300000) // Every 5 minutes for testing (300,000 ms)
    public void sweepPendingNotifications() {
        logger.info("Starting notification sweep...");
        
        Set<String> userKeys = redisGuardrailsService.getUsersWithPendingNotifications();
        
        for (String userKey : userKeys) {
            try {
                Long userId = extractUserIdFromKey(userKey);
                List<String> pendingNotifications = redisGuardrailsService.getPendingNotifications(userId);
                
                if (pendingNotifications != null && !pendingNotifications.isEmpty()) {
                    sendSummarizedNotification(userId, pendingNotifications);
                    redisGuardrailsService.clearPendingNotifications(userId);
                }
            } catch (Exception e) {
                logger.error("Error processing notifications for key: {}", userKey, e);
            }
        }
        
        logger.info("Notification sweep completed. Processed {} users with pending notifications.", 
                   userKeys.size());
    }
    
    private void sendSummarizedNotification(Long userId, List<String> notifications) {
        if (notifications.size() == 1) {
            logger.info("Summarized Push Notification to User {}: {}", userId, notifications.get(0));
            return;
        }
        
        // Extract unique bot names from notifications
        Map<String, Long> botInteractions = notifications.stream()
            .collect(Collectors.groupingBy(
                notification -> extractBotName(notification),
                Collectors.counting()
            ));
        
        StringBuilder summary = new StringBuilder("Summarized Push Notification: ");
        
        if (botInteractions.size() == 1) {
            Map.Entry<String, Long> entry = botInteractions.entrySet().iterator().next();
            if (entry.getValue() == 1) {
                summary.append(entry.getKey()).append(" interacted with your post");
            } else {
                summary.append(entry.getKey()).append(" interacted ").append(entry.getValue())
                       .append(" times with your posts");
            }
        } else {
            int totalInteractions = botInteractions.values().stream().mapToInt(Long::intValue).sum();
            summary.append("Bots interacted ").append(totalInteractions).append(" times with your posts");
        }
        
        logger.info("Summarized Push Notification to User {}: {}", userId, summary.toString());
    }
    
    private Long extractUserIdFromKey(String key) {
        // Extract user ID from "user:{id}:pending_notifs"
        String[] parts = key.split(":");
        return Long.parseLong(parts[1]);
    }
    
    private String extractBotName(String notification) {
        // Extract bot name from "Bot {name} {action} your post"
        String[] parts = notification.split(" ");
        return parts.length > 1 ? parts[1] : "Unknown";
    }
}
