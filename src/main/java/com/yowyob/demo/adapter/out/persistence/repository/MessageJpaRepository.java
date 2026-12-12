package com.yowyob.demo.adapter.out.persistence.repository;

import com.yowyob.demo.adapter.out.persistence.entity.MessageEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MessageJpaRepository extends JpaRepository<MessageEntity, Long> {
    List<MessageEntity> findByConversationIdOrderBySentAtAsc(Long conversationId);
}

