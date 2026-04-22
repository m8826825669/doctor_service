package com.doctorfinder.doctor.dto.request;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record UpdateDoctorRequest(
    @Size(max = 100) String name,
    @Size(max = 100) String subSpecialization,
    String qualification,
    @Min(0) @Max(60) Integer experienceYears,
    @DecimalMin("0.0") BigDecimal consultationFee,
    @DecimalMin("0.0") BigDecimal onlineFee,
    @Size(max = 2000) String bio,
    String languagesSpoken,
    String contactEmail,
    String contactPhone,
    String profilePictureUrl
) {}
