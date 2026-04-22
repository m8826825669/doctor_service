package com.doctorfinder.doctor.repository;

import com.doctorfinder.doctor.entity.Schedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ScheduleRepository extends JpaRepository<Schedule, Long> {
    List<Schedule> findByDoctorIdAndActiveTrue(Long doctorId);
    List<Schedule> findAllByActiveTrue();
    List<Schedule> findByDoctorIdAndDayOfWeekAndActiveTrue(Long doctorId, Integer dayOfWeek);
}
