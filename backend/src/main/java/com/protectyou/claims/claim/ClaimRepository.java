package com.protectyou.claims.claim;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClaimRepository extends JpaRepository<Claim, Long> {

    Optional<Claim> findByClaimNumber(String claimNumber);

    /** Claim with policy and claimant loaded in the same query (both are LAZY otherwise). */
    @Query("select c from Claim c join fetch c.policy join fetch c.claimant where c.id = :id")
    Optional<Claim> findDetailById(@Param("id") Long id);
}
