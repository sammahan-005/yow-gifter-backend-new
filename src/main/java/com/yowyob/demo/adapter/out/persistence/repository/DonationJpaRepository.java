package com.yowyob.demo.adapter.out.persistence.repository;

import com.yowyob.demo.adapter.out.persistence.entity.DonationEntity;
import com.yowyob.demo.domain.model.enums.DonationStatus;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DonationJpaRepository extends JpaRepository<DonationEntity, Long>, JpaSpecificationExecutor<DonationEntity> {
    List<DonationEntity> findByDonorIdOrderByCreatedAtDesc(Long donorId);
    Page<DonationEntity> findByStatusOrderByCreatedAtDesc(DonationStatus status, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM DonationEntity d WHERE d.id = :id")
    Optional<DonationEntity> findByIdWithLock(@Param("id") Long id);
}

