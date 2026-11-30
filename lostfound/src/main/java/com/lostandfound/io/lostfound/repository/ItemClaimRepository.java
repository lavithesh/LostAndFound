package com.lostandfound.io.lostfound.repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.lostandfound.io.lostfound.entity.ItemClaim;

public interface ItemClaimRepository extends JpaRepository<ItemClaim, Long> {
    List<ItemClaim> findByRequesterIdOrderByIdDesc(int requesterId);
    List<ItemClaim> findAllByOrderByIdDesc();
    List<ItemClaim> findByItemTypeAndItemIdOrderByIdDesc(ItemClaim.ItemType type, int itemId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select claim from ItemClaim claim where claim.id = :id")
    Optional<ItemClaim> findForReview(long id);
}
