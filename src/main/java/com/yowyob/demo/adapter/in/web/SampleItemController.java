package com.yowyob.demo.adapter.in.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.yowyob.demo.application.port.in.CreateSampleItemCommand;
import com.yowyob.demo.application.port.in.ManageSampleItemsUseCase;
import com.yowyob.demo.domain.model.SampleItem;

@RestController
@RequestMapping("/api/sample-items")
public class SampleItemController {
    private final ManageSampleItemsUseCase useCase;

    public SampleItemController(ManageSampleItemsUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SampleItem create(@RequestHeader("X-Tenant-Id") UUID tenantId,
            @Valid @RequestBody CreateRequest request) {
        return useCase.create(new CreateSampleItemCommand(tenantId, request.name()));
    }

    @GetMapping
    public List<SampleItem> list(@RequestHeader("X-Tenant-Id") UUID tenantId) {
        return useCase.listByTenant(tenantId);
    }

    public record CreateRequest(@NotBlank String name) {
    }
}
