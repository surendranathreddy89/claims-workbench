package com.protectyou.claims.claim;

import java.util.List;

import com.protectyou.claims.common.AppendOnlyRepository;

/** Insert and read only: no update or delete methods by design. */
public interface ClaimEventRepository extends AppendOnlyRepository<ClaimEvent, Long> {

    /** Claim timeline, oldest first; id breaks ties for events in the same microsecond. */
    List<ClaimEvent> findByClaimIdOrderByCreatedAtAscIdAsc(Long claimId);
}
