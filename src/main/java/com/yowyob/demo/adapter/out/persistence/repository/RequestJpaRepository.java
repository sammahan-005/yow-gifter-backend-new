package com.yowyob.demo.adapter.out.persistence.repository;

import com.yowyob.demo.adapter.out.persistence.entity.RequestEntity;
import com.yowyob.demo.domain.model.enums.RequestStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RequestJpaRepository extends JpaRepository<RequestEntity, Long> {
    List<RequestEntity> findByDonationIdOrderByRequestedAtAsc(Long donationId);
    Optional<RequestEntity> findByDonationIdAndStatus(Long donationId, RequestStatus status);
    Optional<RequestEntity> findByDonationIdAndBeneficiaryId(Long donationId, Long beneficiaryId);
    List<RequestEntity> findByBeneficiaryIdOrderByCreatedAtDesc(Long beneficiaryId);
    List<RequestEntity> findByStatusAndExpiresAtBefore(RequestStatus status, Instant now);
    long countByDonationIdAndStatus(Long donationId, RequestStatus status);

    @Query("SELECT COUNT(r) FROM RequestEntity r WHERE r.donation.id = :donationId "
            + "AND r.status IN ('WAITING', 'PRIORITY') "
            + "AND r.requestedAt < :targetTime")
    int countRequestsBefore(@Param("donationId") Long donationId, @Param("targetTime") Instant targetTime);
}

