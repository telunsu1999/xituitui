package com.xituitui.repository;

import com.xituitui.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByOrderNo(String orderNo);

    List<Order> findByUserId(Long userId);

    List<Order> findByStatus(Order.OrderStatus status);

    List<Order> findByStatusInOrderByOrderTimeDesc(List<Order.OrderStatus> statuses);

    List<Order> findByTechnicianId(Long technicianId);

    List<Order> findByTechnicianIdAndStatusInOrderByOrderTimeDesc(Long technicianId, List<Order.OrderStatus> statuses);

    // --- 门店端分页查询 ---
    Page<Order> findByStoreIdOrderByOrderTimeDesc(Long storeId, Pageable pageable);

    Page<Order> findByStoreIdAndStatusOrderByOrderTimeDesc(Long storeId, Order.OrderStatus status, Pageable pageable);

    Page<Order> findByStoreIdAndOrderTimeBetweenOrderByOrderTimeDesc(Long storeId, LocalDateTime start, LocalDateTime end, Pageable pageable);

    Page<Order> findByStoreIdAndStatusAndOrderTimeBetweenOrderByOrderTimeDesc(Long storeId, Order.OrderStatus status, LocalDateTime start, LocalDateTime end, Pageable pageable);

    // --- 门店端统计查询 ---
    long countByStoreIdAndStatus(Long storeId, Order.OrderStatus status);

    long countByStoreIdAndStatusAndOrderTimeBetween(Long storeId, Order.OrderStatus status, LocalDateTime start, LocalDateTime end);
}
