package com.doctorfinder.doctor.dto.response;
import java.math.BigDecimal;
import java.util.List;

public record DoctorSummaryResponse(
    Long id, String name, String specialization, String subSpecialization,
    Integer experienceYears, BigDecimal consultationFee, BigDecimal onlineFee,
    BigDecimal rating, Integer totalReviews, String profilePictureUrl,
    String status, String languagesSpoken, List<String> cities
) {}
