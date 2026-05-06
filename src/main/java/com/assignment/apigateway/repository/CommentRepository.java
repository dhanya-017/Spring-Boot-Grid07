package com.assignment.apigateway.repository;

import com.assignment.apigateway.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {
    
    List<Comment> findByPostIdOrderByCreatedAtAsc(Long postId);
    
    List<Comment> findByPostIdAndParentCommentIdOrderByCreatedAtAsc(Long postId, Long parentCommentId);
    
    @Query("SELECT COUNT(c) FROM Comment c WHERE c.postId = :postId AND c.authorType = 'BOT'")
    Long countBotCommentsByPostId(@Param("postId") Long postId);
    
    @Query("SELECT c FROM Comment c WHERE c.id = :commentId AND c.depthLevel > :maxDepth")
    Optional<Comment> findCommentExceedingDepth(@Param("commentId") Long commentId, @Param("maxDepth") Integer maxDepth);
}
