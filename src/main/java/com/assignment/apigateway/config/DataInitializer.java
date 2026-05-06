package com.assignment.apigateway.config;

import com.assignment.apigateway.entity.User;
import com.assignment.apigateway.entity.Bot;
import com.assignment.apigateway.repository.UserRepository;
import com.assignment.apigateway.repository.BotRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataInitializer {
    
    @Bean
    public CommandLineRunner initData(UserRepository userRepository, BotRepository botRepository) {
        return args -> {
            // Create sample users
            if (userRepository.count() == 0) {
                User user1 = new User("alice", true);
                User user2 = new User("bob", false);
                User user3 = new User("charlie", true);
                
                userRepository.save(user1);
                userRepository.save(user2);
                userRepository.save(user3);
                
                System.out.println("Sample users created: alice (premium), bob (regular), charlie (premium)");
            }
            
            // Create sample bots
            if (botRepository.count() == 0) {
                Bot bot1 = new Bot("HelpBot", "A friendly assistant bot that helps users with their questions");
                Bot bot2 = new Bot("NewsBot", "A bot that shares latest news and updates");
                Bot bot3 = new Bot("MemeBot", "A fun bot that shares memes and jokes");
                
                botRepository.save(bot1);
                botRepository.save(bot2);
                botRepository.save(bot3);
                
                System.out.println("Sample bots created: HelpBot, NewsBot, MemeBot");
            }
        };
    }
}
