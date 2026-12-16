package com.protectyou.claims.claim;

import java.util.List;
import java.util.Optional;

import com.protectyou.claims.common.AppendOnlyRepository;

/** Insert and read only: no update or delete methods by design. */
public interface ClaimEventRepository extends AppendOnlyRepository<ClaimEvent, Long> {

    /** Claim timeline, oldest first; id breaks ties for events in the same microsecond. */
    List<ClaimEvent> findByClaimIdOrderByCreatedAtAscIdAsc(Long claimId);

    /** Claim timeline, newest first. */
    List<ClaimEvent> findByClaimIdOrderByCreatedAtDescIdDesc(Long claimId);

    /** Latest event of a type into a status, e.g. when the claim was last CLOSED. */
    Optional<ClaimEvent> findFirstByClaimIdAndEventTypeAndToStatusOrderByCreatedAtDescIdDesc(
            Long claimId, ClaimEventType eventType, ClaimStatus toStatus);
}
