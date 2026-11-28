package com.example.ucs067.studentmanagement.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI campusFlowOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("CampusFlow — Smart Student Management System API")
                        .version("1.0.0")
                        .description("REST API for CampusFlow Enterprise Student Management Platform, "
                                + "preserving Enterprise Java Lab Experiments 1–9 (/hello, /students, /courses) "
                                + "alongside versioned /api/v1 enterprise endpoints.")
                        .contact(new Contact().name("CampusFlow Engineering").email("ucs067@example.com")))
                .schemaRequirement("basicAuth", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("basic"));
    }
}
