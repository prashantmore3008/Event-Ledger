package com.src.event.eventledgerapi.repo;

import com.src.event.eventledgerapi.model.EventEntity;

import java.util.List;
import java.util.Optional;

public interface EventDao {
    Optional<EventEntity> findByEventId(String eventId);
    List<EventEntity> findByAccountIdOrderByEventTimestampAsc(String accountId);
    List<EventEntity> findByAccountId(String accountId);
}

