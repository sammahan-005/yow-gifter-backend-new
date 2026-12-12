package com.yowyob.demo.application.port.in;

import java.util.List;
import java.util.UUID;
import com.yowyob.demo.domain.model.SampleItem;

public interface ManageSampleItemsUseCase {
    SampleItem create(CreateSampleItemCommand command);
    List<SampleItem> listByTenant(UUID tenantId);
}
