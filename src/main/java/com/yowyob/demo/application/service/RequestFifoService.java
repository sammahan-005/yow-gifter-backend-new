package com.yowyob.demo.application.service;

import com.yowyob.demo.adapter.in.web.dto.RequestDto;
import com.yowyob.demo.adapter.out.persistence.entity.ConversationEntity;
import com.yowyob.demo.adapter.out.persistence.entity.DonationEntity;
import com.yowyob.demo.adapter.out.persistence.entity.RequestEntity;
import com.yowyob.demo.adapter.out.persistence.entity.UserEntity;
import com.yowyob.demo.adapter.out.persistence.repository.ConversationJpaRepository;
import com.yowyob.demo.adapter.out.persistence.repository.DonationJpaRepository;
import com.yowyob.demo.adapter.out.persistence.repository.RequestJpaRepository;
import com.yowyob.demo.adapter.out.persistence.repository.UserJpaRepository;
import com.yowyob.demo.domain.model.enums.DonationStatus;
import com.yowyob.demo.domain.model.enums.RequestStatus;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RequestFifoService {

    private static final Logger LOGGER = LoggerFactory.getLogger(RequestFifoService.class);

    private final RequestJpaRepository requestRepository;
    private final DonationJpaRepository donationRepository;
    private final UserJpaRepository userRepository;
    private final ConversationJpaRepository conversationRepository;

    @Value("${app.fifo.ttl-hours:48}")
    private long ttlHours;

    public RequestFifoService(
            RequestJpaRepository requestRepository,
            DonationJpaRepository donationRepository,
            UserJpaRepository userRepository,
            ConversationJpaRepository conversationRepository
    ) {
        this.requestRepository = requestRepository;
        this.donationRepository = donationRepository;
        this.userRepository = userRepository;
        this.conversationRepository = conversationRepository;
    }

    @Transactional
    public RequestDto joinQueue(Long donationId, String userEmail) {
        DonationEntity donation = donationRepository.findByIdWithLock(donationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Don introuvable."));

        if (donation.getStatus() == DonationStatus.GIVEN || donation.getStatus() == DonationStatus.SUSPENDED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ce don n'est plus disponible.");
        }

        UserEntity beneficiary = getUserByEmail(userEmail);

        if (donation.getDonor().getId().equals(beneficiary.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Un donateur ne peut pas demander son propre don.");
        }

        Optional<RequestEntity> existing = requestRepository.findByDonationIdAndBeneficiaryId(donationId, beneficiary.getId());
        if (existing.isPresent()
                && (existing.get().getStatus() == RequestStatus.WAITING || existing.get().getStatus() == RequestStatus.PRIORITY)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vous êtes déjà inscrit dans la file d'attente de cet objet.");
        }

        Instant serverTimestamp = Instant.now();
        Optional<RequestEntity> activePriority = requestRepository.findByDonationIdAndStatus(donationId, RequestStatus.PRIORITY);

        RequestEntity request = existing.orElseGet(() -> {
            RequestEntity r = new RequestEntity();
            r.setDonation(donation);
            r.setBeneficiary(beneficiary);
            return r;
        });
        request.setRequestedAt(serverTimestamp);
        request.setExpiresAt(null);

        if (activePriority.isEmpty()) {
            request.setStatus(RequestStatus.PRIORITY);
            request.setExpiresAt(serverTimestamp.plus(ttlHours, ChronoUnit.HOURS));
            donation.setStatus(DonationStatus.RESERVED);
            donationRepository.save(donation);
            createConversationIfNotExist(donation, donation.getDonor(), beneficiary);
        } else {
            request.setStatus(RequestStatus.WAITING);
        }

        request = requestRepository.save(request);
        return mapToRequestDto(request, getQueuePosition(request));
    }

    @Transactional
    public void cancelRequest(Long requestId, String userEmail) {
        RequestEntity request = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Demande introuvable."));

        UserEntity user = getUserByEmail(userEmail);
        if (!request.getBeneficiary().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Action non autorisée.");
        }

        boolean wasPriority = request.getStatus() == RequestStatus.PRIORITY;
        request.setStatus(RequestStatus.CANCELLED);
        requestRepository.save(request);

        if (wasPriority) {
            LOGGER.info("Désistement du bénéficiaire prioritaire pour le don {}. Promotion du suivant...", request.getDonation().getId());
            promoteNextInQueue(request.getDonation());
        }
    }

    @Scheduled(fixedRate = 60000)
    @Transactional
    public void checkTtlExpirations() {
        Instant now = Instant.now();
        List<RequestEntity> expiredRequests = requestRepository.findByStatusAndExpiresAtBefore(RequestStatus.PRIORITY, now);

        for (RequestEntity req : expiredRequests) {
            LOGGER.info("Expiration du TTL pour la demande {} (Don {}).", req.getId(), req.getDonation().getId());
            req.setStatus(RequestStatus.EXPIRED);
            requestRepository.save(req);
            promoteNextInQueue(req.getDonation());
        }
    }

    @Transactional
    public void promoteNextInQueue(DonationEntity donation) {
        List<RequestEntity> queue = requestRepository.findByDonationIdOrderByRequestedAtAsc(donation.getId());

        Optional<RequestEntity> nextInLine = queue.stream()
                .filter(r -> r.getStatus() == RequestStatus.WAITING)
                .findFirst();

        if (nextInLine.isPresent()) {
            RequestEntity promoted = nextInLine.get();
            promoted.setStatus(RequestStatus.PRIORITY);
            promoted.setExpiresAt(Instant.now().plus(ttlHours, ChronoUnit.HOURS));
            requestRepository.save(promoted);

            donation.setStatus(DonationStatus.RESERVED);
            donationRepository.save(donation);

            createConversationIfNotExist(donation, donation.getDonor(), promoted.getBeneficiary());
            LOGGER.info("Bénéficiaire {} promu prioritaire pour le don {}.", promoted.getBeneficiary().getUsername(), donation.getId());
        } else {
            donation.setStatus(DonationStatus.AVAILABLE);
            donationRepository.save(donation);
            LOGGER.info("Aucun autre demandeur. Le don {} redevient AVAILABLE.", donation.getId());
        }
    }

    @Transactional(readOnly = true)
    public List<RequestDto> getQueueForDonation(Long donationId) {
        List<RequestEntity> list = requestRepository.findByDonationIdOrderByRequestedAtAsc(donationId);
        List<RequestDto> result = new ArrayList<>();
        int pos = 1;
        for (RequestEntity r : list) {
            if (r.getStatus() == RequestStatus.PRIORITY || r.getStatus() == RequestStatus.WAITING) {
                result.add(mapToRequestDto(r, pos++));
            }
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<RequestDto> getUserRequests(String userEmail) {
        UserEntity user = getUserByEmail(userEmail);
        List<RequestEntity> userRequests = requestRepository.findByBeneficiaryIdOrderByCreatedAtDesc(user.getId());
        List<RequestDto> dtos = new ArrayList<>();
        for (RequestEntity r : userRequests) {
            dtos.add(mapToRequestDto(r, getQueuePosition(r)));
        }
        return dtos;
    }

    private int getQueuePosition(RequestEntity target) {
        if (target.getStatus() == RequestStatus.PRIORITY) return 1;
        if (target.getStatus() != RequestStatus.WAITING) return 0;

        int countBefore = requestRepository.countRequestsBefore(
                target.getDonation().getId(),
                target.getRequestedAt()
        );
        return 1 + countBefore;
    }

    private void createConversationIfNotExist(DonationEntity donation, UserEntity donor, UserEntity beneficiary) {
        conversationRepository.findByDonationIdAndBeneficiaryId(donation.getId(), beneficiary.getId())
                .orElseGet(() -> {
                    ConversationEntity conv = new ConversationEntity();
                    conv.setDonation(donation);
                    conv.setDonor(donor);
                    conv.setBeneficiary(beneficiary);
                    return conversationRepository.save(conv);
                });
    }

    private UserEntity getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable."));
    }

    private RequestDto mapToRequestDto(RequestEntity request, int position) {
        UserEntity b = request.getBeneficiary();
        return new RequestDto(
                request.getId(),
                request.getDonation().getId(),
                request.getDonation().getTitle(),
                b.getId(),
                DtoMapper.toUserPublicDto(b),
                request.getStatus(),
                position,
                request.getRequestedAt(),
                request.getExpiresAt(),
                request.getCreatedAt()
        );
    }
}

