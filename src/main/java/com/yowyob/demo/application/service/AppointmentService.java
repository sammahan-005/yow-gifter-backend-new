package com.yowyob.demo.application.service;

import com.yowyob.demo.adapter.in.web.dto.AppointmentDto;
import com.yowyob.demo.adapter.out.persistence.entity.AppointmentEntity;
import com.yowyob.demo.adapter.out.persistence.entity.ConversationEntity;
import com.yowyob.demo.adapter.out.persistence.entity.DonationEntity;
import com.yowyob.demo.adapter.out.persistence.entity.DonationImageEntity;
import com.yowyob.demo.adapter.out.persistence.entity.UserEntity;
import com.yowyob.demo.adapter.out.persistence.repository.AppointmentJpaRepository;
import com.yowyob.demo.adapter.out.persistence.repository.ConversationJpaRepository;
import com.yowyob.demo.adapter.out.persistence.repository.DonationImageJpaRepository;
import com.yowyob.demo.adapter.out.persistence.repository.DonationJpaRepository;
import com.yowyob.demo.adapter.out.persistence.repository.RequestJpaRepository;
import com.yowyob.demo.adapter.out.persistence.repository.UserJpaRepository;
import com.yowyob.demo.domain.model.enums.AppointmentStatus;
import com.yowyob.demo.domain.model.enums.DonationStatus;
import com.yowyob.demo.domain.model.enums.NotificationType;
import com.yowyob.demo.domain.model.enums.RequestStatus;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AppointmentService {

    private static final Logger LOGGER = LoggerFactory.getLogger(AppointmentService.class);
    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 8;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AppointmentJpaRepository appointmentRepository;
    private final ConversationJpaRepository conversationRepository;
    private final UserJpaRepository userRepository;
    private final DonationJpaRepository donationRepository;
    private final DonationImageJpaRepository donationImageRepository;
    private final RequestJpaRepository requestRepository;
    private final NotificationService notificationService;

    public AppointmentService(
            AppointmentJpaRepository appointmentRepository,
            ConversationJpaRepository conversationRepository,
            UserJpaRepository userRepository,
            DonationJpaRepository donationRepository,
            DonationImageJpaRepository donationImageRepository,
            RequestJpaRepository requestRepository,
            NotificationService notificationService
    ) {
        this.appointmentRepository = appointmentRepository;
        this.conversationRepository = conversationRepository;
        this.userRepository = userRepository;
        this.donationRepository = donationRepository;
        this.donationImageRepository = donationImageRepository;
        this.requestRepository = requestRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<AppointmentDto> getMyAppointments(String userEmail) {
        UserEntity user = getUserByEmail(userEmail);
        return appointmentRepository.findUserAppointments(user.getId())
                .stream()
                .map(a -> mapToDto(a, user))
                .toList();
    }

    @Transactional
    public AppointmentDto schedule(Long conversationId, Instant scheduledAt, String location, String userEmail) {
        return schedule(conversationId, scheduledAt, location, null, null, userEmail);
    }

    @Transactional
    public AppointmentDto schedule(
            Long conversationId,
            Instant scheduledAt,
            String location,
            Double latitude,
            Double longitude,
            String userEmail
    ) {
        if (scheduledAt == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La date du rendez-vous est obligatoire.");
        }
        if (location == null || location.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le lieu du rendez-vous est obligatoire.");
        }
        if ((latitude == null) != (longitude == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La latitude et la longitude doivent être fournies ensemble.");
        }
        if (latitude != null && (!Double.isFinite(latitude) || latitude < -90.0 || latitude > 90.0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Latitude invalide.");
        }
        if (longitude != null && (!Double.isFinite(longitude) || longitude < -180.0 || longitude > 180.0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Longitude invalide.");
        }

        UserEntity user = getUserByEmail(userEmail);
        ConversationEntity conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation introuvable."));

        boolean isParticipant = conversation.getDonor().getId().equals(user.getId())
                || conversation.getBeneficiary().getId().equals(user.getId());
        if (!isParticipant) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès interdit à cette conversation.");
        }

        AppointmentEntity appointment = appointmentRepository.findByConversationId(conversationId)
                .orElseGet(() -> {
                    AppointmentEntity a = new AppointmentEntity();
                    a.setConversation(conversation);
                    a.setHandoverCode(generateHandoverCode());
                    return a;
                });

        appointment.setScheduledAt(scheduledAt);
        appointment.setLocation(location.trim());
        appointment.setLatitude(latitude);
        appointment.setLongitude(longitude);
        appointment.setStatus(AppointmentStatus.SCHEDULED);
        appointment.setReminderSent(false);
        appointment = appointmentRepository.save(appointment);

        UserEntity other = conversation.getDonor().getId().equals(user.getId())
                ? conversation.getBeneficiary()
                : conversation.getDonor();

        notificationService.create(
                other,
                NotificationType.APPOINTMENT_SCHEDULED,
                "Rendez-vous de remise planifié",
                "Un rendez-vous a été fixé pour le don \"" + conversation.getDonation().getTitle() + "\".",
                "/messages"
        );

        return mapToDto(appointment, user);
    }

    @Transactional(readOnly = true)
    public String getHandoverCode(Long appointmentId, String userEmail) {
        UserEntity user = getUserByEmail(userEmail);
        AppointmentEntity appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rendez-vous introuvable."));
        verifyParticipant(appointment, user);
        return appointment.getHandoverCode();
    }

    @Transactional
    public AppointmentDto confirmHandover(Long appointmentId, String code, String userEmail) {
        if (code == null || code.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le code de remise est obligatoire.");
        }

        UserEntity user = getUserByEmail(userEmail);
        AppointmentEntity appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rendez-vous introuvable."));

        verifyParticipant(appointment, user);

        if (appointment.getStatus() == AppointmentStatus.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ce rendez-vous a déjà été confirmé.");
        }
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ce rendez-vous a été annulé.");
        }
        if (!appointment.getHandoverCode().equalsIgnoreCase(code.trim())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Code de remise invalide.");
        }

        appointment.setStatus(AppointmentStatus.COMPLETED);
        appointment.setCompletedAt(Instant.now());
        appointment = appointmentRepository.save(appointment);

        DonationEntity donation = appointment.getConversation().getDonation();
        donation.setStatus(DonationStatus.GIVEN);
        donationRepository.save(donation);

        ConversationEntity conversation = appointment.getConversation();
        requestRepository.findByDonationIdAndBeneficiaryId(donation.getId(), conversation.getBeneficiary().getId())
                .ifPresent(req -> {
                    req.setStatus(RequestStatus.COMPLETED);
                    requestRepository.save(req);
                });
        notificationService.create(
                conversation.getDonor(),
                NotificationType.DONATION_GIVEN,
                "Don remis avec succès",
                "Votre don \"" + donation.getTitle() + "\" a été confirmé comme remis.",
                "/profil"
        );
        notificationService.create(
                conversation.getBeneficiary(),
                NotificationType.DONATION_GIVEN,
                "Objet reçu — Merci !",
                "La remise de \"" + donation.getTitle() + "\" a été confirmée.",
                "/profil"
        );

        return mapToDto(appointment, user);
    }

    @Scheduled(fixedRate = 30 * 60 * 1000)
    @Transactional
    public void sendReminders() {
        Instant now = Instant.now();
        Instant threshold = now.plus(1, ChronoUnit.HOURS);
        List<AppointmentEntity> upcoming = appointmentRepository.findUpcomingForReminder(
                AppointmentStatus.SCHEDULED, now, threshold
        );

        for (AppointmentEntity appointment : upcoming) {
            ConversationEntity c = appointment.getConversation();
            notificationService.create(
                    c.getDonor(),
                    NotificationType.APPOINTMENT_REMINDER,
                    "Rappel : rendez-vous dans moins d'1h",
                    "Votre rendez-vous pour \"" + c.getDonation().getTitle() + "\" approche.",
                    "/messages"
            );
            notificationService.create(
                    c.getBeneficiary(),
                    NotificationType.APPOINTMENT_REMINDER,
                    "Rappel : rendez-vous dans moins d'1h",
                    "Votre rendez-vous pour \"" + c.getDonation().getTitle() + "\" approche.",
                    "/messages"
            );
            appointment.setReminderSent(true);
            appointmentRepository.save(appointment);
            LOGGER.info("Rappel envoyé pour le RDV {}", appointment.getId());
        }
    }

    private void verifyParticipant(AppointmentEntity appointment, UserEntity user) {
        ConversationEntity c = appointment.getConversation();
        boolean isParticipant = c.getDonor().getId().equals(user.getId())
                || c.getBeneficiary().getId().equals(user.getId());
        if (!isParticipant) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès interdit à ce rendez-vous.");
        }
    }

    private String generateHandoverCode() {
        StringBuilder sb = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(CODE_ALPHABET.charAt(RANDOM.nextInt(CODE_ALPHABET.length())));
        }
        return sb.toString();
    }

    private UserEntity getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable."));
    }

    private AppointmentDto mapToDto(AppointmentEntity appointment, UserEntity currentUser) {
        ConversationEntity c = appointment.getConversation();
        boolean isDonor = c.getDonor().getId().equals(currentUser.getId());
        UserEntity other = isDonor ? c.getBeneficiary() : c.getDonor();

        List<DonationImageEntity> images = donationImageRepository
                .findByDonationIdOrderByCreatedAtAsc(c.getDonation().getId());
        String imageUrl = images.isEmpty() ? null : images.get(0).getImageUrl();

        return new AppointmentDto(
                appointment.getId(),
                c.getId(),
                c.getDonation().getId(),
                c.getDonation().getTitle(),
                imageUrl,
                c.getDonation().getStatus().name(),
                appointment.getScheduledAt(),
                appointment.getLocation(),
                appointment.getLatitude(),
                appointment.getLongitude(),
                appointment.getStatus().name(),
                isDonor ? "DONOR" : "BENEFICIARY",
                DtoMapper.toUserPublicDto(other),
                appointment.getCompletedAt()
        );
    }
}

