package com.lostandfound.io.lostfound.service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.lostandfound.io.lostfound.entity.ItemClaim;
import com.lostandfound.io.lostfound.entity.ItemClaim.ItemType;
import com.lostandfound.io.lostfound.entity.ItemClaim.Status;
import com.lostandfound.io.lostfound.repository.ItemClaimRepository;
import com.lostandfound.io.lostfound.repository.foundRepo;
import com.lostandfound.io.lostfound.repository.lostFoundRepo;
import com.lostandfound.io.lostfound.repository.lostRepo;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ItemClaimService {
    private final ItemClaimRepository claims;
    private final lostRepo lostItems;
    private final foundRepo foundItems;
    private final lostFoundRepo users;

    private record Report(int ownerId, String name, String location, LocalDate date, String image) {}
    public record ReportSummary(String location, LocalDate date, String image) {}
    public record Contact(String name, String email, long mobile) {}
    public record ClaimView(long id, ItemType itemType, int itemId, String itemName, String message,
                            Status status, Instant requestedAt, String requesterName, Contact contact,
                            Contact requester, ReportSummary report) {}

    public ClaimView create(ItemType type, int itemId, int requester, String message) {
        var item = report(type, itemId).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Item report not found."));
        if (item.ownerId() == requester) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You already own this report.");
        }
        try {
            var claim = claims.saveAndFlush(new ItemClaim(type, itemId, requester, message.strip()));
            return view(claim, false);
        } catch (DataIntegrityViolationException duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already sent a request for this item.");
        }
    }

    @Transactional(readOnly = true)
    public List<ClaimView> mine(int requester) {
        return claims.findByRequesterIdOrderByIdDesc(requester).stream().map(c -> view(c, false)).toList();
    }

    public record ReceivedRequest(long id, Status status, Instant requestedAt) {}

    @Transactional(readOnly = true)
    public List<ReceivedRequest> received(ItemType type, int itemId, int ownerId) {
        var item = report(type, itemId).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Item report not found."));
        if (item.ownerId() != ownerId) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this report.");
        }
        return claims.findByItemTypeAndItemIdOrderByIdDesc(type, itemId).stream()
                .map(claim -> new ReceivedRequest(claim.getId(), claim.getStatus(), claim.getRequestedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ClaimView> all() {
        return claims.findAllByOrderByIdDesc().stream().map(c -> view(c, true)).toList();
    }

    @Transactional
    public ClaimView review(long id, Status decision) {
        if (decision == Status.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose approve or reject.");
        }
        var claim = claims.findForReview(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Request not found."));
        if (claim.getStatus() != Status.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This request has already been reviewed.");
        }
        if (decision == Status.APPROVED && report(claim.getItemType(), claim.getItemId()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The item report is no longer available.");
        }
        claim.decide(decision);
        return view(claim, true);
    }

    private ClaimView view(ItemClaim claim, boolean admin) {
        var item = report(claim.getItemType(), claim.getItemId());
        Contact contact = null;
        if (claim.getStatus() == Status.APPROVED) {
            contact = item.flatMap(report -> users.findById(report.ownerId()))
                    .map(owner -> new Contact(owner.getName(), owner.getEmail(), owner.getMobile()))
                    .orElse(null);
        }
        Contact requester = admin ? users.findById(claim.getRequesterId())
                .map(account -> new Contact(account.getName(), account.getEmail(), account.getMobile()))
                .orElse(null) : null;
        ReportSummary summary = admin ? item.map(entry ->
                new ReportSummary(entry.location(), entry.date(), entry.image())).orElse(null) : null;
        return new ClaimView(claim.getId(), claim.getItemType(), claim.getItemId(),
                item.map(Report::name).orElse(null), claim.getMessage(), claim.getStatus(),
                claim.getRequestedAt(), requester == null ? null : requester.name(), contact, requester, summary);
    }

    private Optional<Report> report(ItemType type, int id) {
        return switch (type) {
            case LOST -> lostItems.findById(id).map(item -> new Report(item.getUserId(), item.getItemName(), item.getLocation(), item.getDateLost(), item.getImage()));
            case FOUND -> foundItems.findById(id).map(item -> new Report(item.getUserId(), item.getItemName(), item.getLocation(), item.getDateLost(), item.getImage()));
        };
    }
}
