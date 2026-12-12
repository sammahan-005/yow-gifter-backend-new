package com.yowyob.demo.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;

public record PushSubscriptionRequest(
        @NotBlank(message = "L'endpoint est obligatoire")
        String endpoint,

        @NotBlank(message = "La clé p256dh est obligatoire")
        String p256dh,

        @NotBlank(message = "La clé auth est obligatoire")
        String auth
) {
}

