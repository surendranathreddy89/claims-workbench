package com.protectyou.claims.party;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PartyRepository extends JpaRepository<Party, Long> {

    /** E.g. look up a repairer and make sure the id really is a REPAIRER. */
    Optional<Party> findByIdAndType(Long id, PartyType type);

    List<Party> findByTypeOrderByNameAsc(PartyType type);
}
