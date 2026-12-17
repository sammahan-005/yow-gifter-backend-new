package com.yowyob.demo.application.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import com.yowyob.demo.adapter.in.web.dto.AppointmentDto;
import com.yowyob.demo.adapter.out.persistence.entity.AppointmentEntity;
import com.yowyob.demo.adapter.out.persistence.entity.ConversationEntity;
import com.yowyob.demo.adapter.out.persistence.entity.DonationEntity;
import com.yowyob.demo.adapter.out.persistence.entity.RequestEntity;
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
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    @Mock
    private AppointmentJpaRepository appointmentRepository;
    @Mock
    private ConversationJpaRepository conversationRepository;
    @Mock
    private UserJpaRepository userRepository;
    @Mock
    private DonationJpaRepository donationRepository;
    @Mock
    private DonationImageJpaRepository donationImageRepository;
    @Mock
    private RequestJpaRepository requestRepository;
    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private AppointmentService appointmentService;

    private UserEntity donor;
    private UserEntity beneficiary;
    private DonationEntity donation;
    private ConversationEntity conversation;

    @BeforeEach
    void setUp() {
        donor = new UserEntity();
        donor.setId(1L);
        donor.setEmail("donor@yowgifter.cm");
        donor.setUsername("donor");

        beneficiary = new UserEntity();
        beneficiary.setId(2L);
        beneficiary.setEmail("beneficiary@yowgifter.cm");
        beneficiary.setUsername("beneficiary");

        donation = new DonationEntity();
        donation.setId(10L);
        donation.setDonor(donor);
        donation.setTitle("Livre Java");
        donation.setStatus(DonationStatus.RESERVED);

        conversation = new ConversationEntity();
        conversation.setId(20L);
        conversation.setDonation(donation);
        conversation.setDonor(donor);
        conversation.setBeneficiary(beneficiary);
    }

    @Test
    void scheduleCreatesAppointmentAndNotifiesCounterpart() {
        Instant when = Instant.now().plus(2, ChronoUnit.HOURS);
        when(userRepository.findByEmail("donor@yowgifter.cm")).thenReturn(Optional.of(donor));
        when(conversationRepository.findById(20L)).thenReturn(Optional.of(conversation));
        when(appointmentRepository.findByConversationId(20L)).thenReturn(Optional.empty());
        when(appointmentRepository.save(any(AppointmentEntity.class))).thenAnswer(inv -> {
            AppointmentEntity a = inv.getArgument(0);
            a.setId(30L);
            return a;
        });
        when(donationImageRepository.findByDonationIdOrderByCreatedAtAsc(10L)).thenReturn(List.of());

        AppointmentDto dto = appointmentService.schedule(20L, when, "Campus ENSPY", "donor@yowgifter.cm");

        assertEquals(30L, dto.id());
        assertEquals("SCHEDULED", dto.status());
        assertEquals("DONOR", dto.role());
        assertEquals("Campus ENSPY", dto.location());
        verify(notificationService).create(
                eq(beneficiary),
                eq(NotificationType.APPOINTMENT_SCHEDULED),
                anyString(),
                anyString(),
                eq("/messages")
        );
    }

    @Test
    void confirmHandoverWithValidCodeCompletesAppointmentAndDonation() {
        AppointmentEntity appointment = new AppointmentEntity();
        appointment.setId(30L);
        appointment.setConversation(conversation);
        appointment.setScheduledAt(Instant.now().plus(1, ChronoUnit.HOURS));
        appointment.setLocation("Campus ENSPY");
        appointment.setStatus(AppointmentStatus.SCHEDULED);
        appointment.setHandoverCode("ABCD1234");

        RequestEntity request = new RequestEntity();
        request.setId(40L);
        request.setDonation(donation);
        request.setBeneficiary(beneficiary);
        request.setStatus(RequestStatus.PRIORITY);

        when(userRepository.findByEmail("donor@yowgifter.cm")).thenReturn(Optional.of(donor));
        when(appointmentRepository.findById(30L)).thenReturn(Optional.of(appointment));
        when(appointmentRepository.save(any(AppointmentEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(requestRepository.findByDonationIdAndBeneficiaryId(10L, 2L)).thenReturn(Optional.of(request));
        when(donationImageRepository.findByDonationIdOrderByCreatedAtAsc(10L)).thenReturn(List.of());

        AppointmentDto dto = appointmentService.confirmHandover(30L, "abcd1234", "donor@yowgifter.cm");

        assertEquals("COMPLETED", dto.status());
        assertEquals(DonationStatus.GIVEN, donation.getStatus());
        assertEquals(RequestStatus.COMPLETED, request.getStatus());
        verify(donationRepository).save(donation);
        verify(requestRepository).save(request);
        verify(notificationService, times(2)).create(any(), eq(NotificationType.DONATION_GIVEN), any(), any(), any());
    }

    @Test
    void confirmHandoverWithWrongCodeThrowsBadRequest() {
        AppointmentEntity appointment = new AppointmentEntity();
        appointment.setId(30L);
        appointment.setConversation(conversation);
        appointment.setStatus(AppointmentStatus.SCHEDULED);
        appointment.setHandoverCode("ABCD1234");

        when(userRepository.findByEmail("donor@yowgifter.cm")).thenReturn(Optional.of(donor));
        when(appointmentRepository.findById(30L)).thenReturn(Optional.of(appointment));

        assertThrows(ResponseStatusException.class,
                () -> appointmentService.confirmHandover(30L, "WRONG999", "donor@yowgifter.cm"));
    }

    @Test
    void scheduleWithCoordinatesPersistsLatitudeAndLongitude() {
        Instant when = Instant.now().plus(2, ChronoUnit.HOURS);
        when(userRepository.findByEmail("donor@yowgifter.cm")).thenReturn(Optional.of(donor));
        when(conversationRepository.findById(20L)).thenReturn(Optional.of(conversation));
        when(appointmentRepository.findByConversationId(20L)).thenReturn(Optional.empty());
        when(appointmentRepository.save(any(AppointmentEntity.class))).thenAnswer(inv -> {
            AppointmentEntity a = inv.getArgument(0);
            a.setId(31L);
            return a;
        });
        when(donationImageRepository.findByDonationIdOrderByCreatedAtAsc(10L)).thenReturn(List.of());

        AppointmentDto dto = appointmentService.schedule(
                20L, when, "Poste de Melen", 3.8667, 11.5167, "donor@yowgifter.cm"
        );

        assertEquals(3.8667, dto.latitude());
        assertEquals(11.5167, dto.longitude());
    }

    @Test
    void scheduleWithPartialOrInvalidCoordinatesThrowsBadRequest() {
        Instant when = Instant.now().plus(2, ChronoUnit.HOURS);

        assertThrows(ResponseStatusException.class,
                () -> appointmentService.schedule(20L, when, "Melen", 3.8667, null, "donor@yowgifter.cm"));
        assertThrows(ResponseStatusException.class,
                () -> appointmentService.schedule(20L, when, "Melen", 95.0, 11.5, "donor@yowgifter.cm"));
        assertThrows(ResponseStatusException.class,
                () -> appointmentService.schedule(20L, when, "Melen", 3.8, 190.0, "donor@yowgifter.cm"));
    }
}

