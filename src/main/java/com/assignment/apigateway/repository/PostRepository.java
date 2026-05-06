package com.assignment.apigateway.repository;

import com.assignment.apigateway.entity.Post;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PostRepository extends JpaRepository<Post, Long> {
    
    @Query("SELECT p FROM Post p WHERE p.id = :postId AND p.authorType = 'USER'")
    Optional<Post> findUserPostById(@Param("postId") Long postId);
    
    @Query("SELECT p FROM Post p WHERE p.id = :postId")
    Optional<Post> findPostWithAuthor(@Param("postId") Long postId);
    
    List<Post> findByAuthorIdAndAuthorType(Long authorId, Post.AuthorType authorType);
}
