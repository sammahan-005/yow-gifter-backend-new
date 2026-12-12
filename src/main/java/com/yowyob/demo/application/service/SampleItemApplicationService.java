package com.yowyob.demo.application.service;

import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yowyob.demo.application.port.in.CreateSampleItemCommand;
import com.yowyob.demo.application.port.in.ManageSampleItemsUseCase;
import com.yowyob.demo.application.port.out.SampleItemRepositoryPort;
import com.yowyob.demo.domain.model.SampleItem;

@Service
@Transactional
public class SampleItemApplicationService implements ManageSampleItemsUseCase {
    private final SampleItemRepositoryPort repository;

    public SampleItemApplicationService(SampleItemRepositoryPort repository) {
        this.repository = repository;
    }

    @Override
    public SampleItem create(CreateSampleItemCommand command) {
        return repository.save(SampleItem.create(command.tenantId(), command.name()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SampleItem> listByTenant(UUID tenantId) {
        return repository.findByTenantId(tenantId);
    }
}
