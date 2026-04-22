package com.doctorfinder.doctor.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI doctorServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("DoctorFinder — Doctor Service API")
                        .description("""
                                Manages doctor profiles, clinics, schedules, and time slots.
                                
                                **Covers:**
                                - Doctor registration & profile management
                                - Clinic management (add / update / delete)
                                - Weekly schedule configuration (working hours per day)
                                - Daily slot generation (runs at midnight via cron, also on schedule create)
                                - Slot availability queries
                                - Admin: approve / reject doctor registrations
                                
                                **Key patterns:**
                                - `@Version` on `TimeSlot` entity for optimistic locking (prevents double-booking)
                                - `resolveUserId()` reads `X-User-Id` header first, then `SecurityContext`
                                - Kafka publishes: `doctor.pending.verification`, `doctor.approved`, `doctor.updated`
                                """)
                        .version("v1.0")
                        .contact(new Contact().name("DoctorFinder").email("dev@doctorfinder.com")))
                .servers(List.of(
                        new Server().url("http://localhost:8083").description("Local dev")))
                .addSecurityItem(new SecurityRequirement().addList("BearerAuth"))
                .components(new Components()
                        .addSecuritySchemes("BearerAuth", new SecurityScheme()
                                .name("BearerAuth")
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
