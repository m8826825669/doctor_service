package com.doctorfinder.doctor.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Doctor — central entity representing a medical professional's profile.
 *
 * NOTE: userId is a reference to auth-service users table.
 * We do NOT have a foreign key across services — cross-service data
 * is shared via events or REST calls, never via DB joins.
 */
@Entity
@Table(
    name = "doctors",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_doctor_user_id", columnNames = "user_id"),
        @UniqueConstraint(name = "uk_doctor_mci",     columnNames = "mci_number")
    },
    indexes = {
        @Index(name = "idx_doctor_specialization", columnList = "specialization"),
        @Index(name = "idx_doctor_status",         columnList = "status"),
        @Index(name = "idx_doctor_rating",         columnList = "rating")
    }
)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Doctor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Reference to auth-service User — not a FK, managed via events */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 100)
    private String specialization;

    @Column(name = "sub_specialization", length = 100)
    private String subSpecialization;

    @Column(length = 255)
    private String qualification;

    @Column(name = "experience_years")
    private Integer experienceYears;

    @Column(name = "consultation_fee", precision = 10, scale = 2)
    private BigDecimal consultationFee;

    @Column(name = "online_fee", precision = 10, scale = 2)
    private BigDecimal onlineFee;

    @Column(columnDefinition = "TEXT")
    private String bio;

    @Column(name = "profile_picture_url")
    private String profilePictureUrl;

    @Column(precision = 3, scale = 1)
    @Builder.Default
    private BigDecimal rating = BigDecimal.ZERO;

    @Column(name = "total_reviews")
    @Builder.Default
    private Integer totalReviews = 0;

    @Column(name = "total_appointments")
    @Builder.Default
    private Integer totalAppointments = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private DoctorStatus status = DoctorStatus.PENDING_VERIFICATION;

    /** MCI (Medical Council of India) registration number */
    @Column(name = "mci_number", length = 50)
    private String mciNumber;

    /** Comma-separated: "English,Hindi,Punjabi" */
    @Column(name = "languages_spoken", length = 255)
    private String languagesSpoken;

    @Column(name = "contact_email", length = 150)
    private String contactEmail;

    @Column(name = "contact_phone", length = 15)
    private String contactPhone;

    @OneToMany(mappedBy = "doctor", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<DoctorClinic> clinics = new ArrayList<>();

    @OneToMany(mappedBy = "doctor", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Schedule> schedules = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // ─── Status lifecycle ─────────────────────────────────────────────────────
    public enum DoctorStatus {
        PENDING_VERIFICATION,   // just registered, awaiting admin approval
        ACTIVE,                 // approved and visible to patients
        INACTIVE,               // temporarily unavailable
        SUSPENDED               // banned by admin
    }
}
