package com.doctorfinder.doctor.dto.response;
import java.time.LocalTime;

public record ScheduleResponse(
    Long id, Long doctorId, Long clinicId,
    Integer dayOfWeek, String dayName,
    LocalTime startTime, LocalTime endTime,
    Integer slotDurationMinutes, Integer maxPatients,
    String consultationType, boolean active
) {}
