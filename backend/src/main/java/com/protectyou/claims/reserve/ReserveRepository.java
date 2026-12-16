package com.protectyou.claims.reserve;

import java.util.List;

import com.protectyou.claims.common.AppendOnlyRepository;

/** Reserve history is insert and read only; a change is a new row. */
public interface ReserveRepository extends AppendOnlyRepository<Reserve, Long> {

    /** Full reserve history of a claim, oldest first. */
    List<Reserve> findByClaimIdOrderByCreatedAtAscIdAsc(Long claimId);
}
