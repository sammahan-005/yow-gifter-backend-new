package com.yowyob.demo.adapter.in.web.controller;

import com.yowyob.demo.adapter.in.web.dto.CreateDonationRequest;
import com.yowyob.demo.adapter.in.web.dto.DonationDto;
import com.yowyob.demo.adapter.in.web.dto.PageResponse;
import com.yowyob.demo.adapter.out.persistence.entity.DonationImageEntity;
import com.yowyob.demo.application.service.DonationImageService;
import com.yowyob.demo.application.service.DonationService;
import com.yowyob.demo.domain.model.enums.DonationStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/donations")
@Tag(name = "Annonces de Dons", description = "Publication, recherche et gestion des dons 100% gratuits")
public class DonationController {

    private final DonationService donationService;
    private final DonationImageService donationImageService;

    public DonationController(DonationService donationService, DonationImageService donationImageService) {
        this.donationService = donationService;
        this.donationImageService = donationImageService;
    }

    @GetMapping
    @Operation(summary = "Lister les dons avec filtres (catégorie, quartier, recherche, statut)")
    public ResponseEntity<PageResponse<DonationDto>> getAvailableDonations(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String neighborhood,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) DonationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<DonationDto> result = donationService.getAvailableDonations(categoryId, neighborhood, q, status, pageRequest);
        return ResponseEntity.ok(PageResponse.of(result, Function.identity()));
    }

    @GetMapping("/my")
    @Operation(summary = "Lister les annonces de dons publiées par l'utilisateur connecté")
    public ResponseEntity<List<DonationDto>> getMyDonations(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(donationService.getDonationsByDonor(userDetails.getUsername()));
    }

    @GetMapping("/images/{imageId}")
    @Operation(summary = "Télécharger le binaire d'une photo de don")
    public ResponseEntity<byte[]> getDonationImage(@PathVariable Long imageId) {
        DonationImageEntity image = donationImageService.getImage(imageId);
        if (image.getImageData() == null || image.getImageData().length == 0) {
            return ResponseEntity.notFound().build();
        }
        MediaType mediaType = MediaType.IMAGE_JPEG;
        if (image.getContentType() != null && !image.getContentType().isBlank()) {
            mediaType = MediaType.parseMediaType(image.getContentType());
        }
        return ResponseEntity.ok()
                .contentType(mediaType)
                .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePublic())
                .body(image.getImageData());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter le détail complet d'une annonce de don")
    public ResponseEntity<DonationDto> getDonationById(@PathVariable Long id) {
        return ResponseEntity.ok(donationService.getDonationById(id));
    }

    @PostMapping
    @Operation(summary = "Publier une nouvelle annonce de don solidaire (0 FCFA)")
    public ResponseEntity<DonationDto> createDonation(
            @Valid @RequestBody CreateDonationRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(donationService.createDonation(request, userDetails.getUsername()));
    }

    @PostMapping(value = "/{id}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Ajouter des photos à une annonce (Contrôle strict REQ-F04 : Refus à la 3ᵉ photo)")
    public ResponseEntity<DonationDto> uploadImages(
            @PathVariable Long id,
            @RequestParam("files") List<MultipartFile> files,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        donationImageService.addImages(id, files, userDetails.getUsername());
        return ResponseEntity.ok(donationService.getDonationById(id));
    }

    @DeleteMapping("/{id}/images/{imageId}")
    @Operation(summary = "Supprimer une photo d'une annonce de don")
    public ResponseEntity<Void> deleteImage(
            @PathVariable Long id,
            @PathVariable Long imageId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        donationImageService.deleteImage(id, imageId, userDetails.getUsername());
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Modifier le statut d'une annonce (AVAILABLE, RESERVED, GIVEN, SUSPENDED)")
    public ResponseEntity<DonationDto> updateStatus(
            @PathVariable Long id,
            @RequestParam DonationStatus status,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(donationService.updateStatus(id, status, userDetails.getUsername()));
    }
}

