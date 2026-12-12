package com.yowyob.demo.application.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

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
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class RequestFifoServiceTest {

    @Mock
    private RequestJpaRepository requestRepository;
    @Mock
    private DonationJpaRepository donationRepository;
    @Mock
    private UserJpaRepository userRepository;
    @Mock
    private ConversationJpaRepository conversationRepository;

    @InjectMocks
    private RequestFifoService requestFifoService;

    private UserEntity donor;
    private UserEntity beneficiary1;
    private UserEntity beneficiary2;
    private DonationEntity donation;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(requestFifoService, "ttlHours", 48L);

        donor = new UserEntity();
        donor.setId(1L);
        donor.setEmail("donor@yowgifter.cm");
        donor.setUsername("donor");

        beneficiary1 = new UserEntity();
        beneficiary1.setId(2L);
        beneficiary1.setEmail("b1@yowgifter.cm");
        beneficiary1.setUsername("b1");

        beneficiary2 = new UserEntity();
        beneficiary2.setId(3L);
        beneficiary2.setEmail("b2@yowgifter.cm");
        beneficiary2.setUsername("b2");

        donation = new DonationEntity();
        donation.setId(10L);
        donation.setDonor(donor);
        donation.setTitle("Calculatrice scientifique");
        donation.setStatus(DonationStatus.AVAILABLE);
    }

    @Test
    void firstRequesterGetsPriorityAndReservesDonation() {
        when(donationRepository.findByIdWithLock(10L)).thenReturn(Optional.of(donation));
        when(userRepository.findByEmail("b1@yowgifter.cm")).thenReturn(Optional.of(beneficiary1));
        when(requestRepository.findByDonationIdAndBeneficiaryId(10L, 2L)).thenReturn(Optional.empty());
        when(requestRepository.findByDonationIdAndStatus(10L, RequestStatus.PRIORITY)).thenReturn(Optional.empty());
        when(conversationRepository.findByDonationIdAndBeneficiaryId(10L, 2L)).thenReturn(Optional.empty());
        when(conversationRepository.save(any(ConversationEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(requestRepository.save(any(RequestEntity.class))).thenAnswer(inv -> {
            RequestEntity r = inv.getArgument(0);
            r.setId(100L);
            return r;
        });

        RequestDto result = requestFifoService.joinQueue(10L, "b1@yowgifter.cm");

        assertEquals(RequestStatus.PRIORITY, result.status());
        assertEquals(1, result.positionInQueue());
        assertNotNull(result.expiresAt());
        assertEquals(DonationStatus.RESERVED, donation.getStatus());
        verify(conversationRepository).save(any(ConversationEntity.class));
    }

    @Test
    void secondRequesterIsPlacedInWaitingQueue() {
        RequestEntity activePriority = new RequestEntity();
        activePriority.setId(100L);
        activePriority.setStatus(RequestStatus.PRIORITY);

        when(donationRepository.findByIdWithLock(10L)).thenReturn(Optional.of(donation));
        when(userRepository.findByEmail("b2@yowgifter.cm")).thenReturn(Optional.of(beneficiary2));
        when(requestRepository.findByDonationIdAndBeneficiaryId(10L, 3L)).thenReturn(Optional.empty());
        when(requestRepository.findByDonationIdAndStatus(10L, RequestStatus.PRIORITY))
                .thenReturn(Optional.of(activePriority));
        when(requestRepository.save(any(RequestEntity.class))).thenAnswer(inv -> {
            RequestEntity r = inv.getArgument(0);
            r.setId(101L);
            return r;
        });
        when(requestRepository.countRequestsBefore(eq(10L), any(Instant.class))).thenReturn(1);

        RequestDto result = requestFifoService.joinQueue(10L, "b2@yowgifter.cm");

        assertEquals(RequestStatus.WAITING, result.status());
        assertEquals(2, result.positionInQueue());
        assertNull(result.expiresAt());
    }

    @Test
    void donorCannotRequestOwnDonation() {
        when(donationRepository.findByIdWithLock(10L)).thenReturn(Optional.of(donation));
        when(userRepository.findByEmail("donor@yowgifter.cm")).thenReturn(Optional.of(donor));

        assertThrows(ResponseStatusException.class,
                () -> requestFifoService.joinQueue(10L, "donor@yowgifter.cm"));
    }

    @Test
    void cancellingPriorityPromotesNextWaitingRequester() {
        RequestEntity priorityReq = new RequestEntity();
        priorityReq.setId(100L);
        priorityReq.setDonation(donation);
        priorityReq.setBeneficiary(beneficiary1);
        priorityReq.setStatus(RequestStatus.PRIORITY);

        RequestEntity waitingReq = new RequestEntity();
        waitingReq.setId(101L);
        waitingReq.setDonation(donation);
        waitingReq.setBeneficiary(beneficiary2);
        waitingReq.setStatus(RequestStatus.WAITING);

        when(requestRepository.findById(100L)).thenReturn(Optional.of(priorityReq));
        when(userRepository.findByEmail("b1@yowgifter.cm")).thenReturn(Optional.of(beneficiary1));
        when(requestRepository.findByDonationIdOrderByRequestedAtAsc(10L))
                .thenReturn(List.of(priorityReq, waitingReq));
        when(conversationRepository.findByDonationIdAndBeneficiaryId(10L, 3L)).thenReturn(Optional.empty());

        requestFifoService.cancelRequest(100L, "b1@yowgifter.cm");

        assertEquals(RequestStatus.CANCELLED, priorityReq.getStatus());
        assertEquals(RequestStatus.PRIORITY, waitingReq.getStatus());
        assertNotNull(waitingReq.getExpiresAt());
        verify(conversationRepository).save(any(ConversationEntity.class));
    }
}

