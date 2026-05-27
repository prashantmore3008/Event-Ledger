package com.src.event.eventledgerapi;

import com.src.event.eventledgerapi.dto.EventRequest;
import com.src.event.eventledgerapi.model.EventEntity;
import com.src.event.eventledgerapi.repo.EventDao;
import com.src.event.eventledgerapi.service.EventService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

public class EventServiceUnitTest {

    static class InMemoryDao implements EventDao {
        private final Map<String, EventEntity> store = new HashMap<>();

        @Override
        public Optional<EventEntity> findByEventId(String eventId) {
            return Optional.ofNullable(store.get(eventId));
        }

        @Override
        public List<EventEntity> findByAccountIdOrderByEventTimestampAsc(String accountId) {
            List<EventEntity> list = new ArrayList<>();
            for (EventEntity e : store.values()) {
                if (accountId.equals(e.getAccountId())) list.add(e);
            }
            list.sort(Comparator.comparing(EventEntity::getEventTimestamp));
            return list;
        }

        @Override
        public List<EventEntity> findByAccountId(String accountId) {
            List<EventEntity> list = new ArrayList<>();
            for (EventEntity e : store.values()) {
                if (accountId.equals(e.getAccountId())) list.add(e);
            }
            return list;
        }

        public void save(EventEntity e) { store.put(e.getEventId(), e); }
    }

    @Test
    void computeBalanceWorksAndOutOfOrderHandled() {
        InMemoryDao dao = new InMemoryDao();
        EventService service = new EventService(dao);

        // ingest two events out of order
        EventRequest later = new EventRequest();
        later.setEventId("e1"); later.setAccountId("A"); later.setType("CREDIT"); later.setAmount(new BigDecimal("200")); later.setCurrency("USD"); later.setEventTimestamp(Instant.parse("2026-05-15T15:00:00Z"));
        EventRequest earlier = new EventRequest();
        earlier.setEventId("e2"); earlier.setAccountId("A"); earlier.setType("DEBIT"); earlier.setAmount(new BigDecimal("50")); earlier.setCurrency("USD"); earlier.setEventTimestamp(Instant.parse("2026-05-15T14:00:00Z"));

        // simulate DAO save inside ingest by pre-saving since EventService will not persist for plain EventDao
        EventEntity eL = new EventEntity(); eL.setEventId(later.getEventId()); eL.setAccountId(later.getAccountId()); eL.setType(later.getType()); eL.setAmount(later.getAmount()); eL.setCurrency(later.getCurrency()); eL.setEventTimestamp(later.getEventTimestamp()); dao.save(eL);
        EventEntity eE = new EventEntity(); eE.setEventId(earlier.getEventId()); eE.setAccountId(earlier.getAccountId()); eE.setType(earlier.getType()); eE.setAmount(earlier.getAmount()); eE.setCurrency(earlier.getCurrency()); eE.setEventTimestamp(earlier.getEventTimestamp()); dao.save(eE);

        // balance should be 150
        assertThat(service.computeBalance("A")).isEqualByComparingTo(new BigDecimal("150"));
    }
}
