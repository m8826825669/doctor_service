package com.doctorfinder.doctor.service.impl;

import com.doctorfinder.doctor.dto.request.CreateClinicRequest;
import com.doctorfinder.doctor.dto.request.CreateDoctorRequest;
import com.doctorfinder.doctor.dto.request.UpdateDoctorRequest;
import com.doctorfinder.doctor.dto.response.ClinicResponse;
import com.doctorfinder.doctor.dto.response.DoctorResponse;
import com.doctorfinder.doctor.dto.response.DoctorSummaryResponse;
import com.doctorfinder.doctor.entity.Clinic;
import com.doctorfinder.doctor.entity.Doctor;
import com.doctorfinder.doctor.exception.DoctorNotFoundException;
import com.doctorfinder.doctor.exception.DuplicateResourceException;
import com.doctorfinder.doctor.exception.UnauthorizedException;
import com.doctorfinder.doctor.repository.ClinicRepository;
import com.doctorfinder.doctor.repository.DoctorRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * DoctorProfileService — manages doctor profiles and clinics.
 * SOLID (SRP): Only profile/clinic concerns, no slot logic (in SlotService).
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class DoctorProfileService {

    private final DoctorRepository  doctorRepository;
    private final ClinicRepository   clinicRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    // ─── Create Profile ───────────────────────────────────────────────────────

    public DoctorResponse createProfile(CreateDoctorRequest req, Long userId) {
        if (doctorRepository.existsByUserId(userId)) {
            throw new DuplicateResourceException("Doctor profile already exists for this user");
        }
        if (req.mciNumber() != null && doctorRepository.existsByMciNumber(req.mciNumber())) {
            throw new DuplicateResourceException("MCI number already registered");
        }

        Doctor doctor = Doctor.builder()
                .userId(userId)
                .name(req.name())
                .specialization(req.specialization())
                .subSpecialization(req.subSpecialization())
                .qualification(req.qualification())
                .experienceYears(req.experienceYears())
                .consultationFee(req.consultationFee())
                .onlineFee(req.onlineFee())
                .bio(req.bio())
                .mciNumber(req.mciNumber())
                .languagesSpoken(req.languagesSpoken())
                .contactEmail(req.contactEmail())
                .contactPhone(req.contactPhone())
                .status(Doctor.DoctorStatus.PENDING_VERIFICATION)
                .build();

        doctor = doctorRepository.save(doctor);
        log.info("Doctor profile created: id={}, userId={}", doctor.getId(), userId);

        // Notify admin via Kafka — admin needs to approve this doctor
        publishEvent("doctor.pending.verification", doctor.getId(),
                Map.of("doctorId", doctor.getId(), "userId", userId, "name", doctor.getName()));

        return toResponse(doctor);
    }

    // ─── Update Profile ───────────────────────────────────────────────────────

    @CacheEvict(value = "doctor-profiles", key = "#doctorId")
    public DoctorResponse updateProfile(Long doctorId, UpdateDoctorRequest req, Long requestingUserId) {
        Doctor doctor = getOrThrow(doctorId);
        validateOwnership(doctor, requestingUserId);

        if (req.name()              != null) doctor.setName(req.name());
        if (req.subSpecialization() != null) doctor.setSubSpecialization(req.subSpecialization());
        if (req.qualification()     != null) doctor.setQualification(req.qualification());
        if (req.experienceYears()   != null) doctor.setExperienceYears(req.experienceYears());
        if (req.consultationFee()   != null) doctor.setConsultationFee(req.consultationFee());
        if (req.onlineFee()         != null) doctor.setOnlineFee(req.onlineFee());
        if (req.bio()               != null) doctor.setBio(req.bio());
        if (req.languagesSpoken()   != null) doctor.setLanguagesSpoken(req.languagesSpoken());
        if (req.contactEmail()      != null) doctor.setContactEmail(req.contactEmail());
        if (req.contactPhone()      != null) doctor.setContactPhone(req.contactPhone());
        if (req.profilePictureUrl() != null) doctor.setProfilePictureUrl(req.profilePictureUrl());

        doctor = doctorRepository.save(doctor);

        // Re-index in Elasticsearch via Kafka event
        publishEvent("doctor.updated", doctorId,
                Map.of("doctorId", doctorId, "action", "UPDATE"));

        return toResponse(doctor);
    }

    // ─── Read ─────────────────────────────────────────────────────────────────

    @Cacheable(value = "doctor-profiles", key = "#doctorId")
    @Transactional(readOnly = true)
    public DoctorResponse getById(Long doctorId) {
        return toResponse(getOrThrow(doctorId));
    }

    @Transactional(readOnly = true)
    public DoctorResponse getByUserId(Long userId) {
        return toResponse(
            doctorRepository.findByUserId(userId)
                .orElseThrow(() -> new DoctorNotFoundException("No doctor profile for user: " + userId))
        );
    }

    @Transactional(readOnly = true)
    public Page<DoctorSummaryResponse> listAll(Pageable pageable) {
        return doctorRepository.findAllByStatus(Doctor.DoctorStatus.ACTIVE, pageable)
                .map(this::toSummaryResponse);
    }

    // ─── Admin Actions ────────────────────────────────────────────────────────

    @CacheEvict(value = "doctor-profiles", key = "#doctorId")
    public void approveDoctor(Long doctorId) {
        Doctor doctor = getOrThrow(doctorId);
        doctor.setStatus(Doctor.DoctorStatus.ACTIVE);
        doctorRepository.save(doctor);

        publishEvent("doctor.approved", doctorId,
                Map.of("doctorId", doctorId, "name", doctor.getName(),
                       "userId", doctor.getUserId()));
        log.info("Doctor approved: {}", doctorId);
    }

    @CacheEvict(value = "doctor-profiles", key = "#doctorId")
    public void suspendDoctor(Long doctorId) {
        Doctor doctor = getOrThrow(doctorId);
        doctor.setStatus(Doctor.DoctorStatus.SUSPENDED);
        doctorRepository.save(doctor);
        log.info("Doctor suspended: {}", doctorId);
    }

    // ─── Rating update (called by appointment-service via event) ──────────────

    @CacheEvict(value = "doctor-profiles", key = "#doctorId")
    public void updateRating(Long doctorId, double newRating, int totalReviews) {
        doctorRepository.updateRating(doctorId, newRating, totalReviews);
        log.info("Rating updated for doctor {}: {} ({} reviews)", doctorId, newRating, totalReviews);
    }

    // ─── Clinic Management ────────────────────────────────────────────────────

    public ClinicResponse addClinic(Long doctorId, CreateClinicRequest req, Long requestingUserId) {
        Doctor doctor = getOrThrow(doctorId);
        validateOwnership(doctor, requestingUserId);

        Clinic clinic = Clinic.builder()
                .name(req.name())
                .address(req.address())
                .city(req.city())
                .state(req.state())
                .pincode(req.pincode())
                .latitude(req.latitude())
                .longitude(req.longitude())
                .phone(req.phone())
                .facilities(req.facilities())
                .workingHours(req.workingHours())
                .build();

        clinic = clinicRepository.save(clinic);
        log.info("Clinic added: {} for doctor {}", clinic.getId(), doctorId);
        return toClinicResponse(clinic, req.primary());
    }

    // ─── Private helpers ──────────────────────────────────────────────────────

    Doctor getOrThrow(Long doctorId) {
        return doctorRepository.findById(doctorId)
                .orElseThrow(() -> new DoctorNotFoundException("Doctor not found: " + doctorId));
    }

    private void validateOwnership(Doctor doctor, Long requestingUserId) {
        if (!doctor.getUserId().equals(requestingUserId)) {
            throw new UnauthorizedException("You can only update your own profile");
        }
    }

    private void publishEvent(String topic, Long key, Object payload) {
        try {
            kafkaTemplate.send(topic, String.valueOf(key), payload);
        } catch (Exception e) {
            log.warn("Kafka publish failed for topic {}: {}", topic, e.getMessage());
        }
    }

    // ─── Mappers ──────────────────────────────────────────────────────────────

    private DoctorResponse toResponse(Doctor d) {
        return new DoctorResponse(
                d.getId(), d.getUserId(), d.getName(), d.getSpecialization(),
                d.getSubSpecialization(), d.getQualification(), d.getExperienceYears(),
                d.getConsultationFee(), d.getOnlineFee(), d.getBio(),
                d.getProfilePictureUrl(), d.getRating(), d.getTotalReviews(),
                d.getTotalAppointments(), d.getStatus().name(), d.getMciNumber(),
                d.getLanguagesSpoken(), d.getContactEmail(), d.getContactPhone(),
                List.of(), List.of(), d.getCreatedAt()
        );
    }

    private DoctorSummaryResponse toSummaryResponse(Doctor d) {
        return new DoctorSummaryResponse(
                d.getId(), d.getName(), d.getSpecialization(), d.getSubSpecialization(),
                d.getExperienceYears(), d.getConsultationFee(), d.getOnlineFee(),
                d.getRating(), d.getTotalReviews(), d.getProfilePictureUrl(),
                d.getStatus().name(), d.getLanguagesSpoken(), List.of()
        );
    }

    private ClinicResponse toClinicResponse(Clinic c, boolean primary) {
        return new ClinicResponse(
                c.getId(), c.getName(), c.getAddress(), c.getCity(), c.getState(),
                c.getPincode(), c.getLatitude(), c.getLongitude(), c.getPhone(),
                c.getFacilities(), c.getWorkingHours(), primary
        );
    }
}
