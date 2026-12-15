package com.yowyob.demo.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;

public record GoogleLoginRequest(
        @NotBlank(message = "Le jeton Google est obligatoire.")
        String idToken
) {
}

