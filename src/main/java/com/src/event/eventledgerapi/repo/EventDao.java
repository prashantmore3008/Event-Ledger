package com.src.event.eventledgerapi.repo;

import com.src.event.eventledgerapi.model.EventEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EventDao extends JpaRepository<EventEntity, Long> {
    Optional<EventEntity> findByEventId(String eventId);
    List<EventEntity> findByAccountIdOrderByEventTimestampAsc(String accountId);
    Page<EventEntity> findByAccountIdOrderByEventTimestampAsc(String accountId, Pageable pageable);
    List<EventEntity> findByAccountId(String accountId);
}
