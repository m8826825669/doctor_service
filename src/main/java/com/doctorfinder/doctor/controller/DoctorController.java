package com.doctorfinder.doctor.controller;

import com.doctorfinder.doctor.dto.request.*;
import com.doctorfinder.doctor.dto.response.*;
import com.doctorfinder.doctor.exception.UnauthorizedException;
import com.doctorfinder.doctor.service.impl.DoctorProfileService;
import com.doctorfinder.doctor.service.impl.SlotManagementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/doctors")
@RequiredArgsConstructor
@Tag(name = "Doctors", description = "Doctor profile, clinic, schedule and slot management")
public class DoctorController {

    private final DoctorProfileService  profileService;
    private final SlotManagementService slotService;

    @PostMapping
    @Operation(summary = "Create doctor profile (DOCTOR role)")
    public ResponseEntity<ApiResponse<DoctorResponse>> createProfile(
            @Valid @RequestBody CreateDoctorRequest req, HttpServletRequest httpReq) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Profile created", profileService.createProfile(req, resolveUserId(httpReq))));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update doctor profile")
    public ResponseEntity<ApiResponse<DoctorResponse>> updateProfile(
            @PathVariable Long id, @Valid @RequestBody UpdateDoctorRequest req, HttpServletRequest httpReq) {
        return ResponseEntity.ok(ApiResponse.success("Profile updated",
                profileService.updateProfile(id, req, resolveUserId(httpReq))));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get doctor by ID (public)")
    public ResponseEntity<ApiResponse<DoctorResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Doctor found", profileService.getById(id)));
    }

    @GetMapping("/me")
    @Operation(summary = "Get my own doctor profile")
    public ResponseEntity<ApiResponse<DoctorResponse>> getMyProfile(HttpServletRequest httpReq) {
        return ResponseEntity.ok(ApiResponse.success("Profile fetched",
                profileService.getByUserId(resolveUserId(httpReq))));
    }

    @GetMapping
    @Operation(summary = "List all active doctors (public, paginated)")
    public ResponseEntity<ApiResponse<Page<DoctorSummaryResponse>>> listAll(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success("Doctors fetched", profileService.listAll(pageable)));
    }

    @PostMapping("/{id}/clinics")
    @Operation(summary = "Add clinic to doctor profile")
    public ResponseEntity<ApiResponse<ClinicResponse>> addClinic(
            @PathVariable Long id, @Valid @RequestBody CreateClinicRequest req, HttpServletRequest httpReq) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Clinic added", profileService.addClinic(id, req, resolveUserId(httpReq))));
    }

    @PatchMapping("/{id}/approve")
    @Operation(summary = "Approve doctor (ADMIN only)")
    public ResponseEntity<ApiResponse<Void>> approve(@PathVariable Long id, HttpServletRequest httpReq) {
        requireRole(httpReq, "ADMIN");
        profileService.approveDoctor(id);
        return ResponseEntity.ok(ApiResponse.success("Doctor approved", null));
    }

    @PatchMapping("/{id}/suspend")
    @Operation(summary = "Suspend doctor (ADMIN only)")
    public ResponseEntity<ApiResponse<Void>> suspend(@PathVariable Long id, HttpServletRequest httpReq) {
        requireRole(httpReq, "ADMIN");
        profileService.suspendDoctor(id);
        return ResponseEntity.ok(ApiResponse.success("Doctor suspended", null));
    }

    @PostMapping("/{id}/schedules")
    @Operation(summary = "Create weekly schedule (auto-generates slots for next 30 days)")
    public ResponseEntity<ApiResponse<ScheduleResponse>> createSchedule(
            @PathVariable Long id, @Valid @RequestBody ScheduleRequest req, HttpServletRequest httpReq) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Schedule created",
                        slotService.createSchedule(id, req, resolveUserId(httpReq))));
    }

    @GetMapping("/{id}/slots")
    @Operation(summary = "Get available slots for a date (public)")
    public ResponseEntity<ApiResponse<List<TimeSlotResponse>>> getAvailableSlots(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(ApiResponse.success("Slots fetched", slotService.getAvailableSlots(id, date)));
    }

    @GetMapping("/{id}/slots/all")
    @Operation(summary = "Get all slots for date including booked (doctor view)")
    public ResponseEntity<ApiResponse<List<TimeSlotResponse>>> getAllSlots(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(ApiResponse.success("All slots fetched", slotService.getAllSlotsForDate(id, date)));
    }

    @PatchMapping("/slots/{slotId}/block")
    @Operation(summary = "Block a slot (doctor time off)")
    public ResponseEntity<ApiResponse<Void>> blockSlot(
            @PathVariable Long slotId, HttpServletRequest httpReq) {
        slotService.blockSlot(slotId, resolveUserId(httpReq));
        return ResponseEntity.ok(ApiResponse.success("Slot blocked", null));
    }

    // Internal — called by appointment-service
    @PatchMapping("/slots/{slotId}/lock")
    public ResponseEntity<Boolean> lockSlot(@PathVariable Long slotId, @RequestParam Long appointmentId) {
        return ResponseEntity.ok(slotService.lockSlot(slotId, appointmentId));
    }

    @PatchMapping("/slots/{slotId}/release")
    public ResponseEntity<Void> releaseSlot(@PathVariable Long slotId) {
        slotService.releaseSlot(slotId);
        return ResponseEntity.ok().build();
    }

 // Get single slot
    @GetMapping("/{doctorId}/slots/{slotId}")
    public ResponseEntity<TimeSlotResponse> getSlot(@PathVariable Long doctorId,
                                                      @PathVariable Long slotId) {
        return ResponseEntity.ok(slotService.getSlot(doctorId, slotId));
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private Long resolveUserId(HttpServletRequest req) {
        // 1. API Gateway header (production)
        String header = req.getHeader("X-User-Id");
        if (header != null && !header.isBlank()) return Long.parseLong(header);
        // 2. SecurityContext principal (direct testing via Postman with Bearer token)
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof String p && !p.equals("anonymousUser")) {
            return Long.parseLong(p);
        }
        throw new UnauthorizedException("Cannot resolve authenticated user — send a Bearer token");
    }

    private String resolveRole(HttpServletRequest req) {
        String header = req.getHeader("X-User-Role");
        if (header != null && !header.isBlank()) return header;
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && !auth.getAuthorities().isEmpty()) {
            return auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
        }
        return "";
    }

    private void requireRole(HttpServletRequest req, String required) {
        if (!required.equals(resolveRole(req)))
            throw new UnauthorizedException(required + " access required");
    }
}
