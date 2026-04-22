package com.doctorfinder.doctor.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "clinics",
    indexes = {
        @Index(name = "idx_clinic_city",  columnList = "city"),
        @Index(name = "idx_clinic_state", columnList = "state")
    }
)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Clinic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String address;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(nullable = false, length = 100)
    private String state;

    @Column(length = 10)
    private String pincode;

    // FIX: Double maps to SQL FLOAT — precision/scale not allowed.
    // Use plain @Column for Double fields, or switch to BigDecimal if you need exact scale.
    @Column
    private Double latitude;

    @Column
    private Double longitude;

    @Column(length = 15)
    private String phone;

    @Column(columnDefinition = "TEXT")
    private String facilities;

    @Column(name = "working_hours", length = 100)
    private String workingHours;

    @OneToMany(mappedBy = "clinic", cascade = CascadeType.ALL)
    @Builder.Default
    private List<DoctorClinic> doctors = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}