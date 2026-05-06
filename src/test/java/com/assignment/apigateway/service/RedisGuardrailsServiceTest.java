package com.assignment.apigateway.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.ListOperations;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RedisGuardrailsServiceTest {

    private RedisTemplate<String, String> redisTemplate;
    private ValueOperations<String, String> valueOperations;
    private ListOperations<String, String> listOperations;
    private RedisGuardrailsService redisGuardrailsService;

    @BeforeEach
    void setUp() {
        redisTemplate = mock(RedisTemplate.class);
        valueOperations = mock(ValueOperations.class);
        listOperations = mock(ListOperations.class);
        
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(redisTemplate.opsForList()).thenReturn(listOperations);
        
        redisGuardrailsService = new RedisGuardrailsService(redisTemplate);
    }

    @Test
    void testCanBotReplyToPost_BelowLimit() {
        // Given
        when(valueOperations.increment(anyString())).thenReturn(50L);
        when(redisTemplate.expire(anyString(), any(Duration.class))).thenReturn(true);

        // When
        boolean result = redisGuardrailsService.canBotReplyToPost(1L);

        // Then
        assertTrue(result);
        verify(valueOperations).increment("post:1:bot_count");
        verify(redisTemplate).expire("post:1:bot_count", Duration.ofDays(30));
    }

    @Test
    void testCanBotReplyToPost_ExceedsLimit() {
        // Given
        when(valueOperations.increment(anyString())).thenReturn(101L);
        when(valueOperations.increment(anyString(), anyLong())).thenReturn(100L);

        // When
        boolean result = redisGuardrailsService.canBotReplyToPost(1L);

        // Then
        assertFalse(result);
        verify(valueOperations).increment("post:1:bot_count");
        verify(valueOperations).increment("post:1:bot_count", -1); // rollback
    }

    @Test
    void testIsCommentDepthValid_ValidDepth() {
        assertTrue(redisGuardrailsService.isCommentDepthValid(10));
        assertTrue(redisGuardrailsService.isCommentDepthValid(20));
    }

    @Test
    void testIsCommentDepthValid_ExceedsLimit() {
        assertFalse(redisGuardrailsService.isCommentDepthValid(21));
    }

    @Test
    void testIsBotOnCooldown_NoCooldown() {
        // Given
        when(redisTemplate.hasKey(anyString())).thenReturn(false);

        // When
        boolean result = redisGuardrailsService.isBotOnCooldown(1L, 2L);

        // Then
        assertFalse(result);
        verify(redisTemplate).hasKey("cooldown:bot_1:human_2");
    }

    @Test
    void testIsBotOnCooldown_OnCooldown() {
        // Given
        when(redisTemplate.hasKey(anyString())).thenReturn(true);

        // When
        boolean result = redisGuardrailsService.isBotOnCooldown(1L, 2L);

        // Then
        assertTrue(result);
    }

    @Test
    void testIncrementViralityScore() {
        // Given
        when(valueOperations.increment(anyString(), anyLong())).thenReturn(25L);
        when(redisTemplate.expire(anyString(), any(Duration.class))).thenReturn(true);

        // When
        redisGuardrailsService.incrementViralityScore(1L, 25);

        // Then
        verify(valueOperations).increment("post:1:virality_score", 25);
        verify(redisTemplate).expire("post:1:virality_score", Duration.ofDays(30));
    }

    @Test
    void testGetViralityScore_ExistingScore() {
        // Given
        when(valueOperations.get(anyString())).thenReturn("100");

        // When
        Long score = redisGuardrailsService.getViralityScore(1L);

        // Then
        assertEquals(100L, score);
        verify(valueOperations).get("post:1:virality_score");
    }

    @Test
    void testGetViralityScore_NoScore() {
        // Given
        when(valueOperations.get(anyString())).thenReturn(null);

        // When
        Long score = redisGuardrailsService.getViralityScore(1L);

        // Then
        assertEquals(0L, score);
    }
}
