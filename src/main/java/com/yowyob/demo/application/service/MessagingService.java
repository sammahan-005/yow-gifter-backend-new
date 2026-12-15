package com.yowyob.demo.application.service;

import com.yowyob.demo.adapter.in.web.dto.ConversationDto;
import com.yowyob.demo.adapter.in.web.dto.MessageDto;
import com.yowyob.demo.adapter.out.persistence.entity.ConversationEntity;
import com.yowyob.demo.adapter.out.persistence.entity.DonationImageEntity;
import com.yowyob.demo.adapter.out.persistence.entity.MessageEntity;
import com.yowyob.demo.adapter.out.persistence.entity.UserEntity;
import com.yowyob.demo.adapter.out.persistence.repository.ConversationJpaRepository;
import com.yowyob.demo.adapter.out.persistence.repository.DonationImageJpaRepository;
import com.yowyob.demo.adapter.out.persistence.repository.MessageJpaRepository;
import com.yowyob.demo.adapter.out.persistence.repository.UserJpaRepository;
import com.yowyob.demo.domain.model.enums.DonationStatus;
import com.yowyob.demo.domain.model.enums.NotificationType;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MessagingService {

    private static final Logger LOGGER = LoggerFactory.getLogger(MessagingService.class);

    private final ConversationJpaRepository conversationRepository;
    private final MessageJpaRepository messageRepository;
    private final UserJpaRepository userRepository;
    private final DonationImageJpaRepository donationImageRepository;
    private final NotificationService notificationService;

    public MessagingService(
            ConversationJpaRepository conversationRepository,
            MessageJpaRepository messageRepository,
            UserJpaRepository userRepository,
            DonationImageJpaRepository donationImageRepository,
            NotificationService notificationService
    ) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.donationImageRepository = donationImageRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<ConversationDto> getUserConversations(String userEmail) {
        UserEntity user = getUserByEmail(userEmail);
        List<ConversationEntity> conversations = conversationRepository.findUserConversations(user.getId());

        List<ConversationDto> dtos = new ArrayList<>();
        for (ConversationEntity c : conversations) {
            UserEntity contact = c.getDonor().getId().equals(user.getId()) ? c.getBeneficiary() : c.getDonor();
            List<MessageEntity> msgs = messageRepository.findByConversationIdOrderBySentAtAsc(c.getId());
            MessageEntity lastMsg = msgs.isEmpty() ? null : msgs.get(msgs.size() - 1);
            List<DonationImageEntity> images = donationImageRepository.findByDonationIdOrderByCreatedAtAsc(c.getDonation().getId());
            String imageUrl = images.isEmpty() ? null : images.get(0).getImageUrl();

            dtos.add(new ConversationDto(
                    c.getId(),
                    c.getDonation().getId(),
                    c.getDonation().getTitle(),
                    imageUrl,
                    c.getDonation().getStatus().name(),
                    c.getDonor().getId(),
                    DtoMapper.displayName(c.getDonor()),
                    c.getBeneficiary().getId(),
                    DtoMapper.displayName(c.getBeneficiary()),
                    DtoMapper.toUserPublicDto(contact),
                    lastMsg != null ? lastMsg.getContent() : "",
                    lastMsg != null ? lastMsg.getSentAt() : c.getCreatedAt(),
                    c.getCreatedAt()
            ));
        }
        return dtos;
    }

    @Transactional
    public List<MessageDto> getMessages(Long conversationId, String userEmail) {
        ConversationEntity conversation = getConversationAndVerifyAccess(conversationId, userEmail);
        UserEntity user = getUserByEmail(userEmail);

        List<MessageEntity> messages = messageRepository.findByConversationIdOrderBySentAtAsc(conversation.getId());

        boolean updated = false;
        for (MessageEntity m : messages) {
            if (!m.getSender().getId().equals(user.getId()) && !m.isRead()) {
                m.setDelivered(true);
                m.setRead(true);
                updated = true;
            }
        }
        if (updated) {
            messageRepository.saveAll(messages);
        }

        return messages.stream()
                .map(m -> new MessageDto(
                        m.getId(),
                        m.getConversation().getId(),
                        m.getSender().getId(),
                        DtoMapper.displayName(m.getSender()),
                        m.getContent(),
                        m.getSentAt(),
                        m.getSender().getId().equals(user.getId()),
                        m.isDelivered(),
                        m.isRead()
                ))
                .toList();
    }

    @Transactional
    public MessageDto sendMessage(Long conversationId, String content, String userEmail) {
        if (content == null || content.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le contenu du message ne peut pas être vide.");
        }

        ConversationEntity conversation = getConversationAndVerifyAccess(conversationId, userEmail);
        DonationStatus donationStatus = conversation.getDonation().getStatus();
        if (donationStatus == DonationStatus.GIVEN || donationStatus == DonationStatus.SUSPENDED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ce don n'est plus actif, la conversation est clôturée."
            );
        }
        UserEntity sender = getUserByEmail(userEmail);

        MessageEntity message = new MessageEntity();
        message.setConversation(conversation);
        message.setSender(sender);
        message.setContent(content.trim());
        message.setDelivered(false);
        message.setRead(false);

        message = messageRepository.save(message);

        try {
            UserEntity recipient = conversation.getDonor().getId().equals(sender.getId())
                    ? conversation.getBeneficiary()
                    : conversation.getDonor();

            notificationService.create(
                    recipient,
                    NotificationType.NEW_MESSAGE,
                    "Nouveau message",
                    DtoMapper.displayName(sender) + " vous a envoyé un message.",
                    "/messages?conv=" + conversation.getId()
            );
        } catch (Exception e) {
            LOGGER.error("Impossible d'envoyer la notification, mais le message est sauvegardé.", e);
        }

        return new MessageDto(
                message.getId(),
                conversation.getId(),
                sender.getId(),
                DtoMapper.displayName(sender),
                message.getContent(),
                message.getSentAt(),
                true,
                false,
                false
        );
    }

    private ConversationEntity getConversationAndVerifyAccess(Long conversationId, String userEmail) {
        ConversationEntity conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation introuvable."));

        UserEntity user = getUserByEmail(userEmail);

        boolean isParticipant = conversation.getDonor().getId().equals(user.getId())
                || conversation.getBeneficiary().getId().equals(user.getId());

        if (!isParticipant) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès interdit à cette conversation privée.");
        }
        return conversation;
    }

    private UserEntity getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable."));
    }
}

