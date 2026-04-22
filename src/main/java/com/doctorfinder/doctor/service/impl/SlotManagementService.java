package com.doctorfinder.doctor.service.impl;

import com.doctorfinder.doctor.dto.request.ScheduleRequest;
import com.doctorfinder.doctor.dto.response.ScheduleResponse;
import com.doctorfinder.doctor.dto.response.TimeSlotResponse;
import com.doctorfinder.doctor.entity.Doctor;
import com.doctorfinder.doctor.entity.Schedule;
import com.doctorfinder.doctor.entity.TimeSlot;
import com.doctorfinder.doctor.exception.DoctorNotFoundException;
import com.doctorfinder.doctor.exception.SlotException;
import com.doctorfinder.doctor.exception.UnauthorizedException;
import com.doctorfinder.doctor.repository.DoctorRepository;
import com.doctorfinder.doctor.repository.ScheduleRepository;
import com.doctorfinder.doctor.repository.TimeSlotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * SlotManagementService
 *
 * Two responsibilities (still SRP — both are about slot lifecycle):
 *  1. Schedule management (create weekly recurring availability)
 *  2. Slot generation (materialise schedule into concrete bookable TimeSlots)
 *
 * SLOT GENERATION ALGORITHM:
 *  For each active schedule → for each date in next N days matching dayOfWeek
 *  → generate slots from startTime to endTime in slotDuration increments.
 *  Idempotent — skips dates that already have slots.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class SlotManagementService {

    private final DoctorRepository   doctorRepository;
    private final ScheduleRepository scheduleRepository;
    private final TimeSlotRepository timeSlotRepository;

    @Value("${app.slot.generate-days-ahead:30}")
    private int generateDaysAhead;

    // ─── Create Schedule ──────────────────────────────────────────────────────

    public ScheduleResponse createSchedule(Long doctorId, ScheduleRequest req, Long requestingUserId) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new DoctorNotFoundException("Doctor not found: " + doctorId));

        // Ownership check — only the doctor themselves can set schedule
        if (!doctor.getUserId().equals(requestingUserId)) {
            throw new UnauthorizedException("You can only set your own schedule");
        }

        // Validate time range
        if (!req.endTime().isAfter(req.startTime())) {
            throw new SlotException("End time must be after start time");
        }

        Schedule schedule = Schedule.builder()
                .doctor(doctor)
                .clinicId(req.clinicId())
                .dayOfWeek(req.dayOfWeek())
                .startTime(req.startTime())
                .endTime(req.endTime())
                .slotDurationMinutes(req.slotDurationMinutes() != null ? req.slotDurationMinutes() : 15)
                .maxPatients(req.maxPatients() != null ? req.maxPatients() : 20)
                .consultationType(Schedule.ConsultationType.valueOf(req.consultationType()))
                .active(true)
                .build();

        schedule = scheduleRepository.save(schedule);

        // Immediately generate slots for the next N days
        generateSlotsForSchedule(schedule, LocalDate.now(), LocalDate.now().plusDays(generateDaysAhead));
        log.info("Schedule created for doctor {} on day {}, generated slots", doctorId, req.dayOfWeek());

        return toScheduleResponse(schedule);
    }

    // ─── Get Available Slots ──────────────────────────────────────────────────

    @Cacheable(value = "available-slots", key = "#doctorId + ':' + #date")
    @Transactional(readOnly = true)
    public List<TimeSlotResponse> getAvailableSlots(Long doctorId, LocalDate date) {
        return timeSlotRepository
                .findByDoctorIdAndSlotDateAndBookedFalseAndBlockedFalseOrderByStartTime(doctorId, date)
                .stream()
                .map(this::toSlotResponse)
                .collect(Collectors.toList());
    }

    // ─── Get All Slots for a date (for doctor's view) ─────────────────────────

    @Transactional(readOnly = true)
    public List<TimeSlotResponse> getAllSlotsForDate(Long doctorId, LocalDate date) {
        return timeSlotRepository
                .findByDoctorIdAndSlotDateOrderByStartTime(doctorId, date)
                .stream()
                .map(this::toSlotResponse)
                .collect(Collectors.toList());
    }

    // ─── Lock Slot (called by appointment-service) ────────────────────────────

    /**
     * Attempts to lock a slot atomically using a direct UPDATE query.
     * Returns true if slot was successfully locked, false if already taken.
     * The @Version on TimeSlot entity also provides optimistic locking as backup.
     */
    @CacheEvict(value = "available-slots", key = "#doctorId + ':' + #slotDate")
    public boolean lockSlot(Long slotId, Long appointmentId) {
        TimeSlot slot = timeSlotRepository.findById(slotId)
                .orElseThrow(() -> new SlotException("Slot not found: " + slotId));

        if (slot.isBooked() || slot.isBlocked()) {
            log.warn("Slot {} is already taken (booked={}, blocked={})",
                    slotId, slot.isBooked(), slot.isBlocked());
            return false;
        }

        int updated = timeSlotRepository.lockSlot(slotId, appointmentId);
        if (updated == 0) {
            log.warn("Slot {} could not be locked — concurrent booking?", slotId);
            return false;
        }

        log.info("Slot {} locked for appointment {}", slotId, appointmentId);
        return true;
    }

    // ─── Release Slot (called when payment fails / appointment cancelled) ──────

    public void releaseSlot(Long slotId) {
        int updated = timeSlotRepository.releaseSlot(slotId);
        if (updated > 0) {
            log.info("Slot {} released", slotId);
        } else {
            log.warn("Slot {} not found for release", slotId);
        }
    }

    // ─── Block Slot (doctor blocks time off) ──────────────────────────────────

    public void blockSlot(Long slotId, Long requestingUserId) {
        TimeSlot slot = timeSlotRepository.findById(slotId)
                .orElseThrow(() -> new SlotException("Slot not found: " + slotId));

        // Verify the slot belongs to the requesting doctor
        Doctor doctor = doctorRepository.findByUserId(requestingUserId)
                .orElseThrow(() -> new DoctorNotFoundException("Doctor profile not found"));

        if (!slot.getDoctorId().equals(doctor.getId())) {
            throw new UnauthorizedException("Cannot block another doctor's slot");
        }

        slot.setBlocked(true);
        timeSlotRepository.save(slot);
        log.info("Slot {} blocked by doctor {}", slotId, doctor.getId());
    }

    // ─── Scheduled: Daily slot generation ────────────────────────────────────

    /**
     * Runs every day at midnight.
     * Generates slots for the next N days for all active schedules.
     * Idempotent — safe to run multiple times.
     */
    @Scheduled(cron = "0 0 0 * * *")
    public void dailySlotGeneration() {
        LocalDate from = LocalDate.now();
        LocalDate to   = from.plusDays(generateDaysAhead);

        List<Schedule> active = scheduleRepository.findAllByActiveTrue();
        log.info("Daily slot generation: {} active schedules, generating {} to {}",
                active.size(), from, to);

        for (Schedule schedule : active) {
            generateSlotsForSchedule(schedule, from, to);
        }
    }

    public TimeSlotResponse getSlot(Long doctorId, Long slotId) {
        TimeSlot slot = timeSlotRepository.findById(slotId)
            .orElseThrow(() -> new RuntimeException("Slot not found"));
        return toResponse(slot);
    }

   

    public void releaseSlot(Long doctorId, Long slotId) {
        TimeSlot slot = timeSlotRepository.findById(slotId)
            .orElseThrow(() -> new RuntimeException("Slot not found"));
        slot.setBooked(false);
        timeSlotRepository.save(slot);
    }
    // ─── Core Slot Generation Algorithm ──────────────────────────────────────

    /**
     * Materialises a recurring Schedule into concrete TimeSlot rows
     * for a given date range.
     *
     * Steps:
     *  1. Iterate each date in [from, to]
     *  2. Check if date matches schedule's dayOfWeek
     *  3. Skip if slots already exist for this date+schedule (idempotency)
     *  4. Generate one slot per slotDuration interval between startTime and endTime
     *  5. Batch save all generated slots
     */
    private void generateSlotsForSchedule(Schedule schedule, LocalDate from, LocalDate to) {
        DayOfWeek targetDay = DayOfWeek.of(schedule.getDayOfWeek());
        List<TimeSlot> slotsToSave = new ArrayList<>();

        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {

            // Skip if not the right day of week
            if (date.getDayOfWeek() != targetDay) continue;

            // Skip if slots already exist for this schedule+date (idempotency)
            if (timeSlotRepository.existsByScheduleIdAndSlotDate(schedule.getId(), date)) continue;

            // Generate slots for this date
            LocalTime current = schedule.getStartTime();
            while (true) {
                LocalTime slotEnd = current.plusMinutes(schedule.getSlotDurationMinutes());
                if (slotEnd.isAfter(schedule.getEndTime())) break;

                slotsToSave.add(TimeSlot.builder()
                        .doctorId(schedule.getDoctor().getId())
                        .clinicId(schedule.getClinicId())
                        .scheduleId(schedule.getId())
                        .slotDate(date)
                        .startTime(current)
                        .endTime(slotEnd)
                        .booked(false)
                        .blocked(false)
                        .consultationType(schedule.getConsultationType())
                        .build());

                current = slotEnd;
            }
        }

        if (!slotsToSave.isEmpty()) {
            timeSlotRepository.saveAll(slotsToSave);
            log.debug("Generated {} slots for schedule {} (doctor {})",
                    slotsToSave.size(), schedule.getId(), schedule.getDoctor().getId());
        }
    }

    // ─── Mappers ──────────────────────────────────────────────────────────────

    private ScheduleResponse toScheduleResponse(Schedule s) {
        String dayName = DayOfWeek.of(s.getDayOfWeek())
                .getDisplayName(TextStyle.FULL, Locale.ENGLISH);
        return new ScheduleResponse(
                s.getId(), s.getDoctor().getId(), s.getClinicId(),
                s.getDayOfWeek(), dayName, s.getStartTime(), s.getEndTime(),
                s.getSlotDurationMinutes(), s.getMaxPatients(),
                s.getConsultationType().name(), s.isActive()
        );
    }

    private TimeSlotResponse toSlotResponse(TimeSlot ts) {
        return new TimeSlotResponse(
                ts.getId(), ts.getDoctorId(), ts.getClinicId(),
                ts.getSlotDate(), ts.getStartTime(), ts.getEndTime(),
                ts.isBooked(), ts.isBlocked(),
                ts.getConsultationType() != null ? ts.getConsultationType().name() : null
        );
    }
    
    private TimeSlotResponse toResponse(TimeSlot slot) {
        return new TimeSlotResponse(
            slot.getId(),
            slot.getDoctorId(),
            slot.getClinicId(),
            slot.getSlotDate(),
            slot.getStartTime(),
            slot.getEndTime(),
            slot.isBooked(),
            slot.isBlocked(),
            slot.getConsultationType() != null ? slot.getConsultationType().name() : null
        );
    }
}
