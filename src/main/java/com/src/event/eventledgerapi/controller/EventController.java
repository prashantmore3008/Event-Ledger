package com.src.event.eventledgerapi.controller;

import com.src.event.eventledgerapi.dto.EventRequest;
import com.src.event.eventledgerapi.model.EventEntity;
import com.src.event.eventledgerapi.service.EventService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
public class EventController {
    private final EventService service;

    public EventController(EventService service) {
        this.service = service;
    }

    @PostMapping("/events")
    public ResponseEntity<EventEntity> postEvent(@Valid @RequestBody EventRequest req) {
        // check existing to decide status code
        boolean existed = service.findByEventId(req.getEventId()).isPresent();
        EventEntity result = service.ingest(req);
        if (existed) {
            return ResponseEntity.ok(result);
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    @GetMapping("/events/{id}")
    public ResponseEntity<EventEntity> getByEventId(@PathVariable String id) {
        return service.findByEventId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/events")
    public Page<EventEntity> listByAccount(
            @RequestParam("account") String account,
            @PageableDefault(size = 20, sort = "eventTimestamp") Pageable pageable) {
        return service.listByAccountOrderedPaginated(account, pageable);
    }

    @GetMapping("/accounts/{accountId}/balance")
    public ResponseEntity<?> balance(@PathVariable String accountId) {
        BigDecimal bal = service.computeBalance(accountId);
        return ResponseEntity.ok().body(bal);
    }
}
