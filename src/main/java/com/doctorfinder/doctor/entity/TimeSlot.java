package com.doctorfinder.doctor.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(
    name = "time_slots",
    indexes = {
        @Index(name = "idx_slot_doctor_date", columnList = "doctor_id, slot_date"),
        @Index(name = "idx_slot_available",   columnList = "is_booked, is_blocked, slot_date")
    }
)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TimeSlot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "doctor_id", nullable = false)
    private Long doctorId;

    @Column(name = "clinic_id")
    private Long clinicId;

    @Column(name = "schedule_id")
    private Long scheduleId;

    @Column(name = "slot_date", nullable = false)
    private LocalDate slotDate;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "is_booked")
    @Builder.Default
    private boolean booked = false;

    @Column(name = "is_blocked")
    @Builder.Default
    private boolean blocked = false;

    @Column(name = "appointment_id", unique = true)
    private Long appointmentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "consultation_type", length = 10)
    private Schedule.ConsultationType consultationType;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    /** Optimistic locking — prevents race conditions on concurrent booking */
    @Version
    private Long version;
}
