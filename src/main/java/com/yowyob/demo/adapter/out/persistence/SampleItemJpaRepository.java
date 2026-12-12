package com.yowyob.demo.adapter.out.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SampleItemJpaRepository extends JpaRepository<SampleItemEntity, UUID> {
    List<SampleItemEntity> findByTenantId(UUID tenantId);
}
