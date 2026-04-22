package com.doctorfinder.doctor.repository;

import com.doctorfinder.doctor.entity.Doctor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    Optional<Doctor> findByUserId(Long userId);
    boolean existsByUserId(Long userId);
    boolean existsByMciNumber(String mciNumber);
    Page<Doctor> findAllByStatus(Doctor.DoctorStatus status, Pageable pageable);

    @Modifying
    @Query("UPDATE Doctor d SET d.rating = :rating, d.totalReviews = :totalReviews WHERE d.id = :id")
    int updateRating(@Param("id") Long id, @Param("rating") double rating, @Param("totalReviews") int totalReviews);

    @Modifying
    @Query("UPDATE Doctor d SET d.status = :status WHERE d.id = :id")
    int updateStatus(@Param("id") Long id, @Param("status") Doctor.DoctorStatus status);

    @Modifying
    @Query("UPDATE Doctor d SET d.totalAppointments = d.totalAppointments + 1 WHERE d.id = :id")
    int incrementAppointments(@Param("id") Long id);
}
