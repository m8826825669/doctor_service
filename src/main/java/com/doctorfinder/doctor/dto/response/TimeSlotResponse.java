package com.doctorfinder.doctor.dto.response;
import java.time.LocalDate;
import java.time.LocalTime;

public record TimeSlotResponse(
    Long id, Long doctorId, Long clinicId,
    LocalDate slotDate, LocalTime startTime, LocalTime endTime,
    boolean booked, boolean blocked, String consultationType
) {}
