package com.doctorfinder.doctor.repository;

import com.doctorfinder.doctor.entity.TimeSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface TimeSlotRepository extends JpaRepository<TimeSlot, Long> {

    List<TimeSlot> findByDoctorIdAndSlotDateAndBookedFalseAndBlockedFalseOrderByStartTime(
            Long doctorId, LocalDate slotDate);

    List<TimeSlot> findByDoctorIdAndSlotDateOrderByStartTime(Long doctorId, LocalDate slotDate);

    boolean existsByScheduleIdAndSlotDate(Long scheduleId, LocalDate slotDate);

    @Modifying
    @Query("UPDATE TimeSlot ts SET ts.booked = true, ts.appointmentId = :appointmentId " +
           "WHERE ts.id = :slotId AND ts.booked = false AND ts.blocked = false")
    int lockSlot(@Param("slotId") Long slotId, @Param("appointmentId") Long appointmentId);

    @Modifying
    @Query("UPDATE TimeSlot ts SET ts.booked = false, ts.appointmentId = null WHERE ts.id = :slotId")
    int releaseSlot(@Param("slotId") Long slotId);
}
