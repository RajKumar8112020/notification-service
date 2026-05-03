package com.example.notification.config;

import org.springframework.boot.autoconfigure.mail.MailProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.Properties;

/**
 * Mail configuration for Spring Boot.
 * This ensures JavaMailSender bean is always available,
 * even in mock/development mode.
 */
@Configuration
@EnableConfigurationProperties(MailProperties.class)
public class MailConfig {

    /**
     * Create JavaMailSender bean with properties from MailProperties.
     * This bean will be created regardless of SMTP configuration validity.
     */
    @Bean
    public JavaMailSender javaMailSender(MailProperties mailProperties) {
        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
        
        // Configure mail server settings
        mailSender.setHost(mailProperties.getHost() != null ? mailProperties.getHost() : "localhost");
        mailSender.setPort(mailProperties.getPort() != null ? mailProperties.getPort() : 25);
        mailSender.setUsername(mailProperties.getUsername());
        mailSender.setPassword(mailProperties.getPassword());
        
        // Configure mail properties
        Properties props = mailSender.getJavaMailProperties();
        mailProperties.getProperties().forEach(props::setProperty);
        
        return mailSender;
    }
}

