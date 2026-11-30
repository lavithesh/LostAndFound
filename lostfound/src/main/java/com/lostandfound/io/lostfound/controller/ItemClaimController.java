package com.lostandfound.io.lostfound.controller;

import java.util.List;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.lostandfound.io.lostfound.entity.ItemClaim.ItemType;
import com.lostandfound.io.lostfound.entity.ItemClaim.Status;
import com.lostandfound.io.lostfound.entity.user;
import com.lostandfound.io.lostfound.service.ItemClaimService;
import com.lostandfound.io.lostfound.service.ItemClaimService.ClaimView;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class ItemClaimController {
    private final ItemClaimService claims;

    public record CreateClaim(@NotNull ItemType itemType, @Positive int itemId,
                              @NotBlank @Size(max = 1000) String message) {}
    public record ReviewClaim(@NotNull Status decision) {}

    @PostMapping("/claims")
    @ResponseStatus(HttpStatus.CREATED)
    public ClaimView create(@Valid @RequestBody CreateClaim request, HttpSession session) {
        return claims.create(request.itemType(), request.itemId(), requireAccount(session).getId(), request.message());
    }

    @GetMapping("/claims/mine")
    public List<ClaimView> mine(HttpSession session) {
        return claims.mine(requireAccount(session).getId());
    }

    @GetMapping("/claims/received")
    public List<ItemClaimService.ReceivedRequest> received(@RequestParam ItemType itemType,
            @RequestParam int itemId, HttpSession session) {
        return claims.received(itemType, itemId, requireAccount(session).getId());
    }

    @GetMapping("/admin/claims")
    public List<ClaimView> adminQueue(HttpSession session) {
        requireAdmin(session);
        return claims.all();
    }

    @PutMapping("/admin/claims/{id}")
    public ClaimView review(@PathVariable long id, @Valid @RequestBody ReviewClaim request, HttpSession session) {
        requireAdmin(session);
        return claims.review(id, request.decision());
    }

    @ExceptionHandler(ResponseStatusException.class)
    public org.springframework.http.ResponseEntity<String> claimError(ResponseStatusException error) {
        return org.springframework.http.ResponseEntity.status(error.getStatusCode()).body(error.getReason());
    }

    private user requireAccount(HttpSession session) {
        if (session.getAttribute("user") instanceof user account) {
            return account;
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to continue.");
    }

    private void requireAdmin(HttpSession session) {
        if (!"ADMIN".equals(requireAccount(session).getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Administrator access is required.");
        }
    }
}
