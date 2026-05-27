package com.src.event.eventledgerapi.repo;

import com.src.event.eventledgerapi.model.EventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EventRepository extends JpaRepository<EventEntity, Long>, EventDao {
    // JpaRepository brings CRUD; EventDao declares methods used by the service
}
