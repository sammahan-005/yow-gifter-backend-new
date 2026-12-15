package com.yowyob.demo.application.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.demo.adapter.in.web.dto.PushSubscriptionRequest;
import com.yowyob.demo.adapter.out.persistence.entity.PushSubscriptionEntity;
import com.yowyob.demo.adapter.out.persistence.entity.UserEntity;
import com.yowyob.demo.adapter.out.persistence.repository.PushSubscriptionJpaRepository;
import com.yowyob.demo.adapter.out.persistence.repository.UserJpaRepository;
import jakarta.annotation.PostConstruct;
import java.security.Security;
import java.util.List;
import java.util.Map;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PushNotificationService {

    private static final Logger LOGGER = LoggerFactory.getLogger(PushNotificationService.class);

    private final PushSubscriptionJpaRepository repository;
    private final UserJpaRepository userRepository;
    private final ObjectMapper objectMapper;

    @Value("${app.push.public-key:}")
    private String publicKey;

    @Value("${app.push.private-key:}")
    private String privateKey;

    @Value("${app.push.subject:mailto:contact@yowgifter.cm}")
    private String subject;

    private PushService pushService;

    public PushNotificationService(
            PushSubscriptionJpaRepository repository,
            UserJpaRepository userRepository,
            ObjectMapper objectMapper
    ) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void init() throws Exception {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
        if (publicKey != null && !publicKey.isBlank() && privateKey != null && !privateKey.isBlank()) {
            this.pushService = new PushService(publicKey, privateKey, subject);
        }
    }

    @Transactional
    public void subscribe(String userEmail, PushSubscriptionRequest request) {
        UserEntity user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable."));

        PushSubscriptionEntity sub = repository.findByEndpoint(request.endpoint())
                .orElseGet(PushSubscriptionEntity::new);
        sub.setUser(user);
        sub.setEndpoint(request.endpoint());
        sub.setP256dh(request.p256dh());
        sub.setAuth(request.auth());
        repository.save(sub);
    }

    @Async
    public void sendPush(Long userId, String title, String body, String link) {
        if (pushService == null) {
            return;
        }
        List<PushSubscriptionEntity> subs = repository.findByUserId(userId);
        if (subs.isEmpty()) {
            return;
        }

        byte[] payloadBytes;
        try {
            payloadBytes = objectMapper.writeValueAsBytes(Map.of(
                    "title", title != null ? title : "",
                    "body", body != null ? body : "",
                    "link", link != null ? link : "/"
            ));
        } catch (Exception e) {
            LOGGER.warn("Failed to serialize push payload: {}", e.getMessage());
            return;
        }

        for (PushSubscriptionEntity sub : subs) {
            try {
                Notification notification = new Notification(
                        sub.getEndpoint(),
                        sub.getP256dh(),
                        sub.getAuth(),
                        payloadBytes
                );
                pushService.send(notification);
            } catch (Exception e) {
                LOGGER.warn("Failed to send push to {}: {}", sub.getEndpoint(), e.getMessage());
            }
        }
    }
}

