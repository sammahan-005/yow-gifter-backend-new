package com.yowyob.demo.adapter.in.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "L'email est obligatoire")
        @Email(message = "Format d'email invalide")
        @Size(max = 254, message = "L'email ne doit pas dépasser 254 caractères")
        String email,

        @NotBlank(message = "Le mot de passe est obligatoire")
        @Size(min = 6, max = 128, message = "Le mot de passe doit comporter entre 6 et 128 caractères")
        String password,

        @NotBlank(message = "Le pseudo est obligatoire")
        String username,

        String firstName,
        String lastName,
        String phone,
        String city,

        @NotBlank(message = "Le quartier est obligatoire")
        String neighborhood,

        Integer age,
        String bio
) {
}

