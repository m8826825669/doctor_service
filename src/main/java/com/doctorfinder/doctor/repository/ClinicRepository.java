package com.doctorfinder.doctor.repository;

import com.doctorfinder.doctor.entity.Clinic;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ClinicRepository extends JpaRepository<Clinic, Long> {
    List<Clinic> findByCity(String city);
    List<Clinic> findByCityAndState(String city, String state);
}
