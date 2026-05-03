package com.example.notification.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * SpringDoc OpenAPI / Swagger UI configuration.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Notification Service API")
                        .version("1.0.0")
                        .description("""
                                Multi-channel notification service supporting Email, SMS, and Push delivery.
                                
                                **Features:**
                                - Send notifications via EMAIL, SMS, or PUSH channels
                                - View full notification history with pagination
                                - Filter by channel, status, or recipient
                                - Retry failed notifications
                                - Aggregated delivery statistics
                                
                                **Mock Mode:** All channels run in mock mode by default — no real emails or
                                SMS messages are sent. Set `notification.email.mock=false` (and configure
                                SMTP) to enable real email delivery.
                                """)
                        .contact(new Contact()
                                .name("Platform Team")
                                .email("platform@company.com"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0")));
    }
}
