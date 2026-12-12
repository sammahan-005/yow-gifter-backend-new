package com.yowyob.demo.adapter.in.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import com.yowyob.demo.application.port.in.ManageSampleItemsUseCase;
import com.yowyob.demo.domain.model.SampleItem;

class SampleItemControllerTest {
    private static final UUID TENANT = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private ManageSampleItemsUseCase useCase;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        useCase = mock(ManageSampleItemsUseCase.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new SampleItemController(useCase))
                .setControllerAdvice(new ApiExceptionHandler()).build();
    }

    @Test
    void createReturnsCreated() throws Exception {
        when(useCase.create(any())).thenReturn(SampleItem.create(TENANT, "Premier"));
        mockMvc.perform(post("/api/sample-items")
                .header("X-Tenant-Id", TENANT)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Premier\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Premier"));
    }

    @Test
    void listReturnsItemsOfTenant() throws Exception {
        when(useCase.listByTenant(TENANT)).thenReturn(List.of(SampleItem.create(TENANT, "Premier")));
        mockMvc.perform(get("/api/sample-items").header("X-Tenant-Id", TENANT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Premier"));
    }

    @Test
    void invalidPayloadIsRejectedWithNormalizedError() throws Exception {
        mockMvc.perform(post("/api/sample-items")
                .header("X-Tenant-Id", TENANT)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void missingTenantHeaderIsRejected() throws Exception {
        mockMvc.perform(get("/api/sample-items")).andExpect(status().isBadRequest());
    }
}
