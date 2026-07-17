package com.xituitui.repository;

import com.xituitui.entity.SalarySettlement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SalarySettlementRepository extends JpaRepository<SalarySettlement, Long> {
    List<SalarySettlement> findByTechnicianIdOrderByCreatedAtDesc(Long technicianId);
}
