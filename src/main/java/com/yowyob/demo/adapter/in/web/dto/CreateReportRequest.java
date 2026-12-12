package com.yowyob.demo.adapter.in.web.dto;

import com.yowyob.demo.domain.model.enums.ReportReason;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateReportRequest(
        @NotNull(message = "Le motif du signalement est obligatoire")
        ReportReason reason,

        @Size(max = 1000, message = "Les détails ne doivent pas dépasser 1000 caractères")
        String details,

        Long donationId
) {
}

