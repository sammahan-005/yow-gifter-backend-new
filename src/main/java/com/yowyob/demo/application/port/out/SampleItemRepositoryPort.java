package com.yowyob.demo.application.port.out;

import java.util.List;
import java.util.UUID;
import com.yowyob.demo.domain.model.SampleItem;

public interface SampleItemRepositoryPort {
    SampleItem save(SampleItem item);
    List<SampleItem> findByTenantId(UUID tenantId);
}
