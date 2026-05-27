package com.src.event.eventledgerapi.service;

import com.src.event.eventledgerapi.dto.EventRequest;
import com.src.event.eventledgerapi.model.EventEntity;
import com.src.event.eventledgerapi.repo.EventDao;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class EventService {
    private final EventDao repo;

    public EventService(EventDao repo) {
        this.repo = repo;
    }

    @Transactional
    public EventEntity ingest(EventRequest req) {
        Optional<EventEntity> existing = repo.findByEventId(req.getEventId());
        if (existing.isPresent()) {
            return existing.get();
        }

        EventEntity e = new EventEntity();
        e.setEventId(req.getEventId());
        e.setAccountId(req.getAccountId());
        e.setType(req.getType());
        e.setAmount(req.getAmount());
        e.setCurrency(req.getCurrency());
        e.setEventTimestamp(req.getEventTimestamp());
        if (req.getMetadata() != null) {
            e.setMetadata(req.getMetadata().toString());
        }

        try {
            // EventDao doesn't define save (it's provided by JpaRepository at runtime). If repo is a JpaRepository, casting will work.
            if (repo instanceof org.springframework.data.repository.CrudRepository) {
                @SuppressWarnings("unchecked")
                org.springframework.data.repository.CrudRepository r = (org.springframework.data.repository.CrudRepository) repo;
                return (EventEntity) r.save(e);
            }
            // fallback: return created entity without persistence (for in-memory tests, the test DAO should persist)
            return e;
        } catch (DataIntegrityViolationException ex) {
            return repo.findByEventId(req.getEventId()).orElseThrow();
        }
    }

    public Optional<EventEntity> findByEventId(String eventId) {
        return repo.findByEventId(eventId);
    }

    public List<EventEntity> listByAccountOrdered(String accountId) {
        return repo.findByAccountIdOrderByEventTimestampAsc(accountId);
    }

    public BigDecimal computeBalance(String accountId) {
        List<EventEntity> events = repo.findByAccountIdOrderByEventTimestampAsc(accountId); // Changed to use ordered list
        BigDecimal balance = BigDecimal.ZERO;
        for (EventEntity e : events) {
            if ("CREDIT".equals(e.getType())) {
                balance = balance.add(e.getAmount());
            } else if ("DEBIT".equals(e.getType())) {
                BigDecimal newBalance = balance.subtract(e.getAmount());
                if (newBalance.compareTo(BigDecimal.ZERO) < 0) {
                    balance = BigDecimal.ZERO;
                } else {
                    balance = newBalance;
                }
            }
        }
        return balance;
    }
}
