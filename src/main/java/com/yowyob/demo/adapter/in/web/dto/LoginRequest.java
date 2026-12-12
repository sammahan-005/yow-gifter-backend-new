package com.yowyob.demo.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "L'identifiant (email ou nom d'utilisateur) est obligatoire")
        @Size(max = 254, message = "L'identifiant est trop long")
        String email,

        @NotBlank(message = "Le mot de passe est obligatoire")
        @Size(max = 128, message = "Le mot de passe ne doit pas dépasser 128 caractères")
        String password
) {
}

