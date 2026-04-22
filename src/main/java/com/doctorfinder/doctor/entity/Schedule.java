package com.doctorfinder.doctor.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalTime;

@Entity
@Table(name = "schedules")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Schedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "doctor_id", nullable = false)
    private Doctor doctor;

    @Column(name = "clinic_id")
    private Long clinicId;

    @Column(name = "day_of_week", nullable = false)
    private Integer dayOfWeek;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "slot_duration_minutes")
    @Builder.Default
    private Integer slotDurationMinutes = 15;

    @Column(name = "max_patients")
    @Builder.Default
    private Integer maxPatients = 20;

    @Enumerated(EnumType.STRING)
    @Column(name = "consultation_type", length = 10)
    @Builder.Default
    private ConsultationType consultationType = ConsultationType.BOTH;

    @Column(name = "is_active")
    @Builder.Default
    private boolean active = true;

    public enum ConsultationType {
        ONLINE, OFFLINE, BOTH
    }
}
