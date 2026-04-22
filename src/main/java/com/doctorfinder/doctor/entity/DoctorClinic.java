package com.doctorfinder.doctor.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
    name = "doctor_clinics",
    uniqueConstraints = @UniqueConstraint(name = "uk_doctor_clinic", columnNames = {"doctor_id", "clinic_id"})
)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DoctorClinic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "doctor_id", nullable = false)
    private Doctor doctor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "clinic_id", nullable = false)
    private Clinic clinic;

    @Column(name = "is_primary")
    @Builder.Default
    private boolean primary = false;
}
