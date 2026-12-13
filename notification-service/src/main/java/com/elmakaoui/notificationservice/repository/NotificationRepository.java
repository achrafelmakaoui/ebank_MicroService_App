package com.elmakaoui.notificationservice.repository;

import com.elmakaoui.notificationservice.entities.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    boolean existsByEventId(String eventId);

    List<Notification> findByCustomerIdOrderByCreatedAtDescIdDesc(Long customerId);

    Optional<Notification> findByIdAndCustomerId(Long id, Long customerId);

    long countByCustomerIdAndReadFalse(Long customerId);

    @Modifying
    @Query("update Notification n set n.read = true where n.customerId = :customerId and n.read = false")
    int markAllAsRead(@Param("customerId") Long customerId);
}
