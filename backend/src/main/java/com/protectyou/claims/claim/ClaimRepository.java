package com.protectyou.claims.claim;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClaimRepository extends JpaRepository<Claim, Long> {

    Optional<Claim> findByClaimNumber(String claimNumber);

    /** Claim with policy and claimant loaded in the same query (both are LAZY otherwise). */
    @Query("select c from Claim c join fetch c.policy join fetch c.claimant where c.id = :id")
    Optional<Claim> findDetailById(@Param("id") Long id);

    /**
     * Version check + bump in one statement, for changes that do not modify claim columns
     * (reserves, payments). Returns 0 if the claim does not exist or the version is stale.
     * The UPDATE also row-locks the claim until commit, so concurrent reserve/payment changes
     * on the same claim run one after the other (the second then gets 0 -> 409).
     * clearAutomatically: later reads in the transaction see the new version.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Claim c set c.version = c.version + 1 where c.id = :id and c.version = :version")
    int incrementVersion(@Param("id") Long id, @Param("version") Long version);
}
