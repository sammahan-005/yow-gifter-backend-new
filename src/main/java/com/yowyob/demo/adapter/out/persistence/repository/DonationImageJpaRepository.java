package com.yowyob.demo.adapter.out.persistence.repository;

import com.yowyob.demo.adapter.out.persistence.entity.DonationImageEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DonationImageJpaRepository extends JpaRepository<DonationImageEntity, Long> {
    List<DonationImageEntity> findByDonationIdOrderByCreatedAtAsc(Long donationId);
    long countByDonationId(Long donationId);
}

