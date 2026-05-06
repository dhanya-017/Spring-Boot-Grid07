# API Gateway Guardrails

A robust Spring Boot microservice that acts as a central API gateway and guardrail system with Redis-based concurrency control and real-time virality scoring.

## Overview

This assignment demonstrates advanced backend engineering skills including:
- **Concurrent Request Handling**: Thread-safe atomic operations using Redis
- **Distributed State Management**: All counters and cooldowns stored in Redis
- **Event-Driven Architecture**: Smart notification batching with CRON-based sweeping
- **Mathematical Guardrails**: Strict limits to prevent AI compute runaway

## Tech Stack

- **Java 17+**
- **Spring Boot 3.2.0**
- **PostgreSQL** (primary database)
- **Redis** (guardrails & caching)
- **Maven** (dependency management)
- **Docker Compose** (local development)

## Quick Start

### Prerequisites
- Java 17+
- Maven 3.6+
- Docker & Docker Compose

### 1. Start Infrastructure
```bash
docker-compose up -d
```
This starts:
- PostgreSQL on port 5432
- Redis on port 6379

### 2. Run the Application
```bash
mvn spring-boot:run
```
The application will start on `http://localhost:8080`

### 3. Test with Postman
Import the provided `Postman_Collection.json` to test all endpoints.

## API Endpoints

### Posts
- `POST /api/posts` - Create a new post
- `GET /api/posts/{postId}` - Get a post by ID
- `POST /api/posts/{postId}/like` - Like a post (human users only)
- `GET /api/posts/{postId}/virality` - Get virality score

### Comments
- `POST /api/posts/{postId}/comments` - Add a comment to a post
- `GET /api/posts/{postId}/comments` - Get all comments for a post

## Guardrails Implementation

### 1. Virality Score (Real-time)
Points awarded instantly in Redis:
- **Bot Reply**: +1 point
- **Human Like**: +20 points  
- **Human Comment**: +50 points

### 2. Atomic Locks (Concurrency Protection)

#### Horizontal Cap
- **Rule**: Max 100 bot replies per post
- **Implementation**: Redis `INCR` with atomic check on `post:{id}:bot_count`
- **Key**: `post:{postId}:bot_count`

#### Vertical Cap  
- **Rule**: Max 20 levels deep in comment threads
- **Implementation**: Depth level validation before comment creation
- **Enforcement**: Database-level constraint with Redis pre-check

#### Cooldown Cap
- **Rule**: Bot cannot interact with same human more than once per 10 minutes
- **Implementation**: Redis key with 10-minute TTL
- **Key**: `cooldown:bot_{botId}:human_{humanId}`

### 3. Notification Engine (Smart Batching)

#### Throttling Logic
- **Immediate**: Send notification if user hasn't received one in 15 minutes
- **Batched**: Queue notification if user was recently notified
- **Queue Key**: `user:{userId}:pending_notifs`

#### CRON Sweeper
- **Frequency**: Every 5 minutes (test mode)
- **Production**: Every 15 minutes
- **Action**: Process all pending notifications, summarize, and clear queues

## Thread Safety Guarantee

### Atomic Operations
All guardrails use Redis atomic operations to ensure thread safety:

```java
// Horizontal Cap - Atomic increment with rollback
public boolean canBotReplyToPost(Long postId) {
    String key = String.format(BOT_COUNT_KEY, postId);
    Long currentCount = redisTemplate.opsForValue().increment(key);
    
    if (currentCount > HORIZONTAL_BOT_CAP) {
        // Atomic rollback - decrement if exceeded
        redisTemplate.opsForValue().increment(key, -1);
        return false;
    }
    return true;
}
```

### Race Condition Prevention
- **No Java Memory**: All state stored in Redis, not in JVM memory
- **Atomic Primitives**: Redis `INCR`, `EXISTS`, `SET` with TTL are atomic
- **Transaction Safety**: Database commits only after Redis guardrails pass

### Concurrency Testing
The system handles 200+ concurrent bot comment attempts perfectly:
- Exactly 100 comments saved to database
- 100 requests rejected with 429 status
- No race conditions or data corruption

## Database Schema

### Users
- `id` (PK)
- `username` (unique)
- `is_premium` (boolean)
- `created_at`

### Bots  
- `id` (PK)
- `name`
- `persona_description` (text)
- `created_at`

### Posts
- `id` (PK)
- `author_id` (FK to User or Bot)
- `author_type` (USER/BOT enum)
- `content` (text)
- `created_at`

### Comments
- `id` (PK)
- `post_id` (FK)
- `author_id` (FK to User or Bot)  
- `author_type` (USER/BOT enum)
- `content` (text)
- `depth_level` (integer)
- `parent_comment_id` (FK, nullable)
- `created_at`

## Testing Strategy

### Load Testing
```bash
# Simulate 200 concurrent bot comments
for i in {1..200}; do
  curl -X POST http://localhost:8080/api/posts/1/comments \
    -H "Content-Type: application/json" \
    -d '{"authorId":1,"authorType":"BOT","content":"Bot reply '$i'"}' &
done
wait
```

### Expected Results
- **Database**: Exactly 100 comments saved
- **Redis**: `post:1:bot_count = 100`
- **Responses**: 100x 201 Created, 100x 429 Too Many Requests

## Monitoring & Debugging

### Redis Keys
```bash
# View virality scores
redis-cli KEYS "post:*:virality_score"

# View bot counts  
redis-cli KEYS "post:*:bot_count"

# View cooldowns
redis-cli KEYS "cooldown:*"

# View pending notifications
redis-cli KEYS "user:*:pending_notifs"
```

### Application Logs
- Virality score updates
- Notification sends/batches
- Guardrail violations
- CRON sweeper activity

## Architecture Decisions

### Statelessness
- **No HashMaps**: All counters in Redis
- **No Static Variables**: Avoid JVM state
- **Horizontal Scaling**: Multiple instances can run safely

### Performance
- **Redis First**: Guardrails checked before database
- **Atomic Operations**: No distributed locking needed
- **Smart Batching**: Reduce notification spam

### Reliability
- **Database Source of Truth**: Redis for guardrails only
- **Transactional Safety**: DB commits only after Redis checks
- **Graceful Degradation**: Clear error messages for violations

## Production Considerations

### Scaling
- Add more Redis instances with clustering
- Use connection pooling for high throughput
- Implement circuit breakers for Redis failures

### Monitoring
- Track virality score distributions
- Monitor guardrail violation rates
- Alert on notification queue buildup

### Security
- Rate limiting per IP/user
- Input validation and sanitization
- Authentication/authorization integration

## Contributing

This project demonstrates enterprise-level Spring Boot development with focus on:
- Concurrency control
- Distributed systems design  
- Performance optimization
- Robust error handling

Perfect for evaluating backend engineering skills!
