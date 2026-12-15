package com.yowyob.demo.application.service;

import com.yowyob.demo.adapter.in.web.dto.NotificationDto;
import com.yowyob.demo.adapter.out.persistence.entity.NotificationEntity;
import com.yowyob.demo.adapter.out.persistence.entity.UserEntity;
import com.yowyob.demo.adapter.out.persistence.repository.NotificationJpaRepository;
import com.yowyob.demo.adapter.out.persistence.repository.UserJpaRepository;
import com.yowyob.demo.domain.model.enums.NotificationType;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Service
public class NotificationService {

    private static final long SSE_TIMEOUT_MS = 30L * 60L * 1000L;

    private final NotificationJpaRepository notificationRepository;
    private final UserJpaRepository userRepository;
    private final PushNotificationService pushNotificationService;
    private final Map<Long, SseEmitter> emitters = new ConcurrentHashMap<>();

    public NotificationService(
            NotificationJpaRepository notificationRepository,
            UserJpaRepository userRepository,
            PushNotificationService pushNotificationService
    ) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.pushNotificationService = pushNotificationService;
    }

    public List<NotificationDto> getMyNotifications(String userEmail) {
        UserEntity user = getUserByEmail(userEmail);
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::mapToDto)
                .toList();
    }

    public long getUnreadCount(String userEmail) {
        UserEntity user = getUserByEmail(userEmail);
        return notificationRepository.countByUserIdAndIsReadFalse(user.getId());
    }

    @Transactional
    public void markAllRead(String userEmail) {
        UserEntity user = getUserByEmail(userEmail);
        notificationRepository.markAllReadForUser(user.getId());
        broadcastRefresh(user.getId());
    }

    @Transactional
    public void markReadByType(String userEmail, List<NotificationType> types) {
        UserEntity user = getUserByEmail(userEmail);
        int updated = notificationRepository.markReadByTypes(user.getId(), types);
        if (updated > 0) {
            broadcastRefresh(user.getId());
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public NotificationEntity create(UserEntity user, NotificationType type, String title, String body, String link) {
        NotificationEntity notification = new NotificationEntity();
        notification.setUser(user);
        notification.setType(type);
        notification.setTitle(title);
        notification.setBody(body);
        notification.setLink(link);
        notification.setRead(false);

        NotificationEntity saved = notificationRepository.save(notification);
        broadcast(user.getId(), mapToDto(saved));
        pushNotificationService.sendPush(user.getId(), title, body, link);
        return saved;
    }

    public SseEmitter subscribe(String userEmail) {
        UserEntity user = getUserByEmail(userEmail);
        Long userId = user.getId();

        SseEmitter previous = emitters.remove(userId);
        if (previous != null) {
            try {
                previous.complete();
            } catch (Exception ignored) {
            }
        }

        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        emitter.onCompletion(() -> emitters.remove(userId, emitter));
        emitter.onTimeout(() -> emitters.remove(userId, emitter));
        emitter.onError(e -> emitters.remove(userId, emitter));
        emitters.put(userId, emitter);

        try {
            emitter.send(SseEmitter.event().name("connected").data("ok"));
        } catch (IOException e) {
            emitters.remove(userId, emitter);
        }
        return emitter;
    }

    @Scheduled(fixedRate = 25_000)
    public void heartbeat() {
        emitters.forEach((userId, emitter) -> {
            try {
                emitter.send(SseEmitter.event().name("ping").data("keep-alive"));
            } catch (IOException e) {
                emitters.remove(userId, emitter);
            }
        });
    }

    private void broadcast(Long userId, NotificationDto dto) {
        SseEmitter emitter = emitters.get(userId);
        if (emitter == null) return;
        try {
            emitter.send(SseEmitter.event().name("notification").data(dto));
        } catch (IOException e) {
            emitters.remove(userId, emitter);
        }
    }

    private void broadcastRefresh(Long userId) {
        SseEmitter emitter = emitters.get(userId);
        if (emitter == null) return;
        try {
            NotificationDto refreshDto = new NotificationDto(null, "REFRESH", null, null, null, null, null);
            emitter.send(SseEmitter.event().name("notification").data(refreshDto));
        } catch (IOException e) {
            emitters.remove(userId, emitter);
        }
    }

    private UserEntity getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable."));
    }

    private NotificationDto mapToDto(NotificationEntity n) {
        return new NotificationDto(
                n.getId(),
                n.getType().name(),
                n.getTitle(),
                n.getBody(),
                n.getLink(),
                n.isRead(),
                n.getCreatedAt()
        );
    }
}

