package com.yowyob.demo.adapter.in.web.controller;

import com.yowyob.demo.adapter.in.web.dto.PushSubscriptionRequest;
import com.yowyob.demo.application.service.PushNotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/push")
@Tag(name = "Notifications Push", description = "Abonnement Web Push (VAPID)")
public class PushController {

    private final PushNotificationService pushNotificationService;

    public PushController(PushNotificationService pushNotificationService) {
        this.pushNotificationService = pushNotificationService;
    }

    @PostMapping("/subscribe")
    @Operation(summary = "Enregistrer un abonnement Web Push pour l'utilisateur connecté")
    public ResponseEntity<Void> subscribe(
            @Valid @RequestBody PushSubscriptionRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        pushNotificationService.subscribe(userDetails.getUsername(), request);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
}

