package com.yowyob.demo.adapter.out.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import com.yowyob.demo.application.port.out.SampleItemRepositoryPort;
import com.yowyob.demo.domain.model.SampleItem;

@Repository
public class SampleItemRepositoryAdapter implements SampleItemRepositoryPort {
    private final SampleItemJpaRepository repository;

    public SampleItemRepositoryAdapter(SampleItemJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public SampleItem save(SampleItem item) {
        return toDomain(repository.save(toEntity(item)));
    }

    @Override
    public List<SampleItem> findByTenantId(UUID tenantId) {
        return repository.findByTenantId(tenantId).stream().map(this::toDomain).toList();
    }

    private SampleItemEntity toEntity(SampleItem item) {
        return new SampleItemEntity(item.id(), item.tenantId(), item.name(), item.createdAt());
    }

    private SampleItem toDomain(SampleItemEntity entity) {
        return new SampleItem(entity.id(), entity.tenantId(), entity.name(), entity.createdAt());
    }
}
