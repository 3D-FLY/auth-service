package com.auth.service.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

@Configuration
public class EmailConfig {
    
    @Bean
    @ConditionalOnProperty(value = "app.email.mock", havingValue = "false", matchIfMissing = false)
    public JavaMailSender javaMailSender() {
        return new JavaMailSenderImpl();
    }
}
