package com.doctorfinder.doctor.dto.response;

public record ClinicResponse(
    Long id, String name, String address, String city, String state,
    String pincode, Double latitude, Double longitude,
    String phone, String facilities, String workingHours, boolean primary
) {}
