package com.yowyob.demo.adapter.out.persistence.repository;

import com.yowyob.demo.adapter.out.persistence.entity.ConversationEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConversationJpaRepository extends JpaRepository<ConversationEntity, Long> {
    @Query("SELECT c FROM ConversationEntity c WHERE c.donor.id = :userId OR c.beneficiary.id = :userId ORDER BY c.createdAt DESC")
    List<ConversationEntity> findUserConversations(@Param("userId") Long userId);

    Optional<ConversationEntity> findByDonationIdAndBeneficiaryId(Long donationId, Long beneficiaryId);
}

