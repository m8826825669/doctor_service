package com.doctorfinder.doctor.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalTime;

// ─── CreateDoctorRequest ──────────────────────────────────────────────────────

public record CreateDoctorRequest(

    @NotBlank(message = "Name is required")
    @Size(max = 100)
    String name,

    @NotBlank(message = "Specialization is required")
    @Size(max = 100)
    String specialization,

    String subSpecialization,

    @NotBlank(message = "Qualification is required")
    String qualification,

    @NotNull(message = "Experience years is required")
    @Min(value = 0, message = "Experience years cannot be negative")
    @Max(value = 60)
    Integer experienceYears,

    @NotNull(message = "Consultation fee is required")
    @DecimalMin(value = "0.0", inclusive = false)
    BigDecimal consultationFee,

    BigDecimal onlineFee,

    @Size(max = 2000)
    String bio,

    String mciNumber,

    String languagesSpoken,

    String contactEmail,

    String contactPhone
) {}
