package com.yowyob.demo.application.service;

import com.yowyob.demo.adapter.in.web.dto.CreateDonationRequest;
import com.yowyob.demo.adapter.in.web.dto.DonationDto;
import com.yowyob.demo.adapter.out.persistence.entity.CategoryEntity;
import com.yowyob.demo.adapter.out.persistence.entity.DonationEntity;
import com.yowyob.demo.adapter.out.persistence.entity.UserEntity;
import com.yowyob.demo.adapter.out.persistence.repository.CategoryJpaRepository;
import com.yowyob.demo.adapter.out.persistence.repository.DonationJpaRepository;
import com.yowyob.demo.adapter.out.persistence.repository.RequestJpaRepository;
import com.yowyob.demo.adapter.out.persistence.repository.UserJpaRepository;
import com.yowyob.demo.domain.exception.BusinessException;
import com.yowyob.demo.domain.exception.ResourceNotFoundException;
import com.yowyob.demo.domain.model.enums.DonationStatus;
import com.yowyob.demo.domain.model.enums.RequestStatus;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DonationService {

    private final DonationJpaRepository donationRepository;
    private final CategoryJpaRepository categoryRepository;
    private final UserJpaRepository userRepository;
    private final RequestJpaRepository requestRepository;
    private final DonationImageService donationImageService;

    public DonationService(
            DonationJpaRepository donationRepository,
            CategoryJpaRepository categoryRepository,
            UserJpaRepository userRepository,
            RequestJpaRepository requestRepository,
            DonationImageService donationImageService
    ) {
        this.donationRepository = donationRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.requestRepository = requestRepository;
        this.donationImageService = donationImageService;
    }

    @Transactional(readOnly = true)
    public Page<DonationDto> getAvailableDonations(
            Long categoryId, String neighborhood, String keyword, DonationStatus status, Pageable pageable
    ) {
        Specification<DonationEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            } else {
                predicates.add(cb.notEqual(root.get("status"), DonationStatus.SUSPENDED));
            }

            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }

            if (neighborhood != null && !neighborhood.isBlank()) {
                String pattern = "%" + neighborhood.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.like(cb.lower(root.get("neighborhood")), pattern));
            }

            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern)
                ));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return donationRepository.findAll(spec, pageable).map(this::mapToDonationDto);
    }

    @Transactional(readOnly = true)
    public DonationDto getDonationById(Long id) {
        DonationEntity donation = donationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Don introuvable avec l'identifiant : " + id));
        return mapToDonationDto(donation);
    }

    @Transactional(readOnly = true)
    public List<DonationDto> getDonationsByDonor(String userEmail) {
        UserEntity donor = getUserByEmail(userEmail);
        return donationRepository.findByDonorIdOrderByCreatedAtDesc(donor.getId())
                .stream()
                .map(this::mapToDonationDto)
                .toList();
    }

    @Transactional
    public DonationDto createDonation(CreateDonationRequest request, String userEmail) {
        UserEntity donor = getUserByEmail(userEmail);

        CategoryEntity category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new BusinessException("Catégorie inexistante."));

        DonationEntity donation = new DonationEntity();
        donation.setDonor(donor);
        donation.setCategory(category);
        donation.setTitle(request.title().trim());
        donation.setDescription(request.description().trim());
        donation.setCondition(request.condition());
        donation.setStatus(DonationStatus.AVAILABLE);
        donation.setCity(request.city() != null ? request.city() : donor.getCity());
        donation.setNeighborhood(request.neighborhood() != null ? request.neighborhood() : donor.getNeighborhood());
        donation.setQuantity(request.quantity() != null && request.quantity() > 0 ? request.quantity() : 1);

        donation = donationRepository.save(donation);
        return mapToDonationDto(donation);
    }

    @Transactional
    public DonationDto updateStatus(Long donationId, DonationStatus newStatus, String userEmail) {
        DonationEntity donation = getDonationAndVerifyOwnership(donationId, userEmail);
        donation.setStatus(newStatus);
        donation = donationRepository.save(donation);

        if (newStatus == DonationStatus.GIVEN) {
            requestRepository.findByDonationIdAndStatus(donationId, RequestStatus.PRIORITY)
                    .ifPresent(priorityReq -> {
                        priorityReq.setStatus(RequestStatus.COMPLETED);
                        requestRepository.save(priorityReq);
                    });
        }

        return mapToDonationDto(donation);
    }

    private DonationEntity getDonationAndVerifyOwnership(Long donationId, String userEmail) {
        DonationEntity donation = donationRepository.findById(donationId)
                .orElseThrow(() -> new ResourceNotFoundException("Don introuvable."));

        if (!donation.getDonor().getEmail().equalsIgnoreCase(userEmail)) {
            throw new BusinessException("Seul le donateur propriétaire de l'annonce est autorisé à effectuer cette action.");
        }
        return donation;
    }

    private UserEntity getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable."));
    }

    public DonationDto mapToDonationDto(DonationEntity donation) {
        List<String> imageUrls = donationImageService.getImageUrlsForDonation(donation.getId());

        long waitingCount = requestRepository.countByDonationIdAndStatus(donation.getId(), RequestStatus.WAITING)
                + requestRepository.countByDonationIdAndStatus(donation.getId(), RequestStatus.PRIORITY);

        return new DonationDto(
                donation.getId(),
                donation.getTitle(),
                donation.getDescription(),
                donation.getCondition(),
                donation.getStatus(),
                donation.getCity(),
                donation.getNeighborhood(),
                donation.getQuantity(),
                donation.getCategory().getId(),
                donation.getCategory().getName(),
                donation.getCategory().getSlug(),
                DtoMapper.toUserPublicDto(donation.getDonor()),
                imageUrls,
                (int) waitingCount,
                donation.getCreatedAt(),
                donation.getUpdatedAt()
        );
    }
}

