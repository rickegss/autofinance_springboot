package com.rickegss.autofinance.controller;

import com.rickegss.autofinance.dto.SubscriptionDTO;
import com.rickegss.autofinance.service.SubscriptionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/subscriptions")
@RequiredArgsConstructor
public class SubscriptionRestController {

    private final SubscriptionService subscriptionService;

    @GetMapping
    public ResponseEntity<List<SubscriptionDTO>> findAll(Principal principal) {
        return ResponseEntity.ok(subscriptionService.findAllByUser(principal.getName()));
    }

    @PostMapping
    public ResponseEntity<SubscriptionDTO> create(@Valid @RequestBody SubscriptionDTO dto, Principal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(subscriptionService.create(principal.getName(), dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SubscriptionDTO> update(
            @PathVariable Long id,
            @Valid @RequestBody SubscriptionDTO dto,
            Principal principal) {
        return ResponseEntity.ok(subscriptionService.update(id, principal.getName(), dto));
    }

    @PatchMapping("/{id}/toggle")
    public ResponseEntity<SubscriptionDTO> toggle(@PathVariable Long id, Principal principal) {
        return ResponseEntity.ok(subscriptionService.toggleActive(id, principal.getName()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, Principal principal) {
        subscriptionService.delete(id, principal.getName());
        return ResponseEntity.noContent().build();
    }
}