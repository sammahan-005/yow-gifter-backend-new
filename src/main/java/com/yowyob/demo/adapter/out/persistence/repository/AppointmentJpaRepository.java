package com.yowyob.demo.adapter.out.persistence.repository;

import com.yowyob.demo.adapter.out.persistence.entity.AppointmentEntity;
import com.yowyob.demo.domain.model.enums.AppointmentStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppointmentJpaRepository extends JpaRepository<AppointmentEntity, Long> {
    Optional<AppointmentEntity> findByConversationId(Long conversationId);

    @Query("SELECT a FROM AppointmentEntity a WHERE a.conversation.donor.id = :userId "
            + "OR a.conversation.beneficiary.id = :userId ORDER BY a.scheduledAt DESC")
    List<AppointmentEntity> findUserAppointments(@Param("userId") Long userId);

    @Query("SELECT a FROM AppointmentEntity a WHERE a.status = :status "
            + "AND a.reminderSent = false "
            + "AND a.scheduledAt > :now "
            + "AND a.scheduledAt < :threshold")
    List<AppointmentEntity> findUpcomingForReminder(
            @Param("status") AppointmentStatus status,
            @Param("now") Instant now,
            @Param("threshold") Instant threshold
    );
}

