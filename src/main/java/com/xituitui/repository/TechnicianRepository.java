package com.xituitui.repository;

import com.xituitui.entity.Technician;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TechnicianRepository extends JpaRepository<Technician, Long> {

    Optional<Technician> findByPhone(String phone);

    List<Technician> findByStatus(Technician.TechnicianStatus status);

    List<Technician> findByStatusIn(List<Technician.TechnicianStatus> statuses);
}
