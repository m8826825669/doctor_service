package com.doctorfinder.doctor.dto.request;
import jakarta.validation.constraints.*;

public record CreateClinicRequest(
    @NotBlank @Size(max = 150) String name,
    @NotBlank String address,
    @NotBlank @Size(max = 100) String city,
    @NotBlank @Size(max = 100) String state,
    String pincode,
    Double latitude,
    Double longitude,
    String phone,
    String facilities,
    String workingHours,
    boolean primary
) {}
