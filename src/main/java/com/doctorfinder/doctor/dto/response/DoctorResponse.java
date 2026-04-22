package com.doctorfinder.doctor.dto.response;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record DoctorResponse(
    Long id, Long userId, String name, String specialization, String subSpecialization,
    String qualification, Integer experienceYears,
    BigDecimal consultationFee, BigDecimal onlineFee,
    String bio, String profilePictureUrl,
    BigDecimal rating, Integer totalReviews, Integer totalAppointments,
    String status, String mciNumber, String languagesSpoken,
    String contactEmail, String contactPhone,
    List<ClinicResponse> clinics, List<ScheduleResponse> schedules,
    LocalDateTime createdAt
) {}
