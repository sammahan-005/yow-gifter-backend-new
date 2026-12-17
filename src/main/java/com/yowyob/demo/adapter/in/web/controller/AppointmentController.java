package com.yowyob.demo.adapter.in.web.controller;

import com.yowyob.demo.adapter.in.web.dto.AppointmentDto;
import com.yowyob.demo.adapter.in.web.dto.HandoverCodeDto;
import com.yowyob.demo.application.service.AppointmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Rendez-vous de remise", description = "Planification, code de remise (QR) et confirmation")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @GetMapping("/appointments")
    @Operation(summary = "Lister tous mes rendez-vous (donateur ou bénéficiaire)")
    public ResponseEntity<List<AppointmentDto>> getMyAppointments(
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(appointmentService.getMyAppointments(userDetails.getUsername()));
    }

    public record ScheduleAppointmentRequest(
            Instant scheduledAt,
            String location,
            Double latitude,
            Double longitude
    ) {}

    @PutMapping("/conversations/{id}/appointment")
    @Operation(summary = "Planifier ou mettre à jour le rendez-vous d'une conversation")
    public ResponseEntity<AppointmentDto> scheduleAppointment(
            @PathVariable Long id,
            @RequestBody ScheduleAppointmentRequest body,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(
                appointmentService.schedule(
                        id,
                        body.scheduledAt(),
                        body.location(),
                        body.latitude(),
                        body.longitude(),
                        userDetails.getUsername()
                )
        );
    }

    @GetMapping("/appointments/{id}/handover-code")
    @Operation(summary = "Récupérer le code de remise (à afficher en QR)")
    public ResponseEntity<HandoverCodeDto> getHandoverCode(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        String code = appointmentService.getHandoverCode(id, userDetails.getUsername());
        return ResponseEntity.ok(new HandoverCodeDto(code));
    }

    @PostMapping("/appointments/{id}/confirm")
    @Operation(summary = "Confirmer la remise avec le code de remise")
    public ResponseEntity<AppointmentDto> confirmHandover(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(
                appointmentService.confirmHandover(id, body.get("code"), userDetails.getUsername())
        );
    }
}

