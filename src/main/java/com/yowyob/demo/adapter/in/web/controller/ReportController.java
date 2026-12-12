package com.yowyob.demo.adapter.in.web.controller;

import com.yowyob.demo.adapter.in.web.dto.CreateReportRequest;
import com.yowyob.demo.application.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users/{userId}/reports")
@Tag(name = "Signalements", description = "Modération et signalement citoyen")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @PostMapping
    @Operation(summary = "Signaler un utilisateur (no-show, demande d'argent, fausse annonce...)")
    public ResponseEntity<Void> reportUser(
            @PathVariable Long userId,
            @Valid @RequestBody CreateReportRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        reportService.reportUser(
                userDetails.getUsername(),
                userId,
                request.reason(),
                request.details(),
                request.donationId()
        );
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
}

