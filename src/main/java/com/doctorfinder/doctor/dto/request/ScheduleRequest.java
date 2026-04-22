package com.doctorfinder.doctor.dto.request;
import jakarta.validation.constraints.*;
import java.time.LocalTime;

public record ScheduleRequest(
    Long clinicId,
    @NotNull @Min(1) @Max(7) Integer dayOfWeek,
    @NotNull LocalTime startTime,
    @NotNull LocalTime endTime,
    @Min(5) @Max(120) Integer slotDurationMinutes,
    @Min(1) @Max(100) Integer maxPatients,
    @NotBlank @Pattern(regexp = "ONLINE|OFFLINE|BOTH") String consultationType
) {}
