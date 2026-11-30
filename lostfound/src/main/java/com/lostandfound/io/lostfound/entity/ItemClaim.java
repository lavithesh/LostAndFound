package com.lostandfound.io.lostfound.entity;

import java.time.Instant;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "item_claims", uniqueConstraints = @UniqueConstraint(
        columnNames = {"item_type", "item_id", "requester_id"}))
@Getter
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
public class ItemClaim {
    public enum ItemType { LOST, FOUND }
    public enum Status { PENDING, APPROVED, REJECTED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "item_type", nullable = false)
    @Enumerated(EnumType.STRING)
    private ItemType itemType;
    @Column(name = "item_id", nullable = false)
    private int itemId;
    @Column(name = "requester_id", nullable = false)
    private int requesterId;
    @Column(nullable = false, length = 1000)
    private String message;
    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private Status status = Status.PENDING;
    @Column(nullable = false)
    private Instant requestedAt = Instant.now();

    public ItemClaim(ItemType itemType, int itemId, int requesterId, String message) {
        this.itemType = itemType;
        this.itemId = itemId;
        this.requesterId = requesterId;
        this.message = message;
    }

    public void decide(Status decision) {
        status = decision;
    }
}
