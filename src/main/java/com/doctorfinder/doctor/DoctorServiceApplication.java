package com.doctorfinder.doctor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * DoctorFinder — Doctor Service
 *
 * Responsibilities:
 *  - Doctor profile management (create, update, approve)
 *  - Clinic management (multi-clinic per doctor)
 *  - Weekly schedule setup (which days, what hours)
 *  - Time slot generation (materialise schedule into bookable slots)
 *  - Slot locking/releasing for appointment-service
 *  - Redis caching for profiles and slots
 *  - Kafka events for search indexing and notifications
 */
@SpringBootApplication
@EnableJpaRepositories(basePackages = "com.doctorfinder.doctor.repository")
@EntityScan(basePackages = "com.doctorfinder.doctor.entity")
@EnableCaching
@EnableAsync
@EnableScheduling
public class DoctorServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(DoctorServiceApplication.class, args);
    }
}
