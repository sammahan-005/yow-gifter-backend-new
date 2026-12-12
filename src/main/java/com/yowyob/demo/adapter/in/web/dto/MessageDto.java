package com.yowyob.demo.adapter.in.web.dto;

import java.time.Instant;

public record MessageDto(
        Long id,
        Long conversationId,
        Long senderId,
        String senderName,
        String content,
        Instant sentAt,
        Boolean isMine,
        Boolean isDelivered,
        Boolean isRead
) {
}

