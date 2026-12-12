package com.yowyob.demo.adapter.in.web.dto;

import com.yowyob.demo.domain.model.enums.DonationCondition;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateDonationRequest(
        @NotNull(message = "La catégorie est obligatoire")
        Long categoryId,

        @NotBlank(message = "Le titre de l'objet est obligatoire")
        @Size(max = 150, message = "Le titre ne doit pas dépasser 150 caractères")
        String title,

        @NotBlank(message = "La description est obligatoire")
        @Size(max = 3000, message = "La description ne doit pas dépasser 3000 caractères")
        String description,

        @NotNull(message = "L'état de l'objet est obligatoire")
        DonationCondition condition,

        @Size(max = 100, message = "La ville ne doit pas dépasser 100 caractères")
        String city,

        @NotBlank(message = "Le quartier de remise est obligatoire")
        @Size(max = 150, message = "Le quartier ne doit pas dépasser 150 caractères")
        String neighborhood,

        @Min(value = 1, message = "La quantité doit être au moins 1")
        @Max(value = 100, message = "La quantité ne peut pas dépasser 100")
        Integer quantity
) {
    public CreateDonationRequest {
        if (quantity == null) {
            quantity = 1;
        }
    }
}

