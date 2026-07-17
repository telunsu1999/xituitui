package com.xituitui.repository;

import com.xituitui.entity.TechAppeal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TechAppealRepository extends JpaRepository<TechAppeal, Long> {
    List<TechAppeal> findByTechnicianIdOrderByCreatedAtDesc(Long technicianId);
    Page<TechAppeal> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);
    Page<TechAppeal> findAllByOrderByCreatedAtDesc(Pageable pageable);
    long countByStatus(String status);
}
