package com.xituitui.repository;

import com.xituitui.entity.TechnicianServiceLink;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TechnicianServiceLinkRepository extends JpaRepository<TechnicianServiceLink, Long> {

    List<TechnicianServiceLink> findByTechnicianIdAndIsActiveTrue(Long technicianId);

    Optional<TechnicianServiceLink> findByTechnicianIdAndServiceItemId(Long technicianId, Long serviceItemId);

    List<TechnicianServiceLink> findByTechnicianId(Long technicianId);

    boolean existsByTechnicianIdAndServiceItemIdAndIsActiveTrue(Long technicianId, Long serviceItemId);
}
