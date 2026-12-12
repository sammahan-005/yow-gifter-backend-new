package com.yowyob.demo.adapter.out.persistence.repository;

import com.yowyob.demo.adapter.out.persistence.entity.PushSubscriptionEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PushSubscriptionJpaRepository extends JpaRepository<PushSubscriptionEntity, Long> {
    List<PushSubscriptionEntity> findByUserId(Long userId);
    Optional<PushSubscriptionEntity> findByEndpoint(String endpoint);
}

