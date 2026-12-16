package com.protectyou.claims.claim;

import java.math.BigDecimal;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.protectyou.claims.common.NotFoundException;
import com.protectyou.claims.reserve.ClaimExposureQuery;

/** Changes claim status and writes the STATUS_CHANGED audit event in ONE transaction. */
@Service
public class ClaimTransitionService {

    private final ClaimRepository claimRepository;
    private final ClaimEventRepository claimEventRepository;
    private final ClaimExposureQuery exposureQuery;
    private final ClaimQueryService claimQueryService;

    public ClaimTransitionService(ClaimRepository claimRepository, ClaimEventRepository claimEventRepository,
                                  ClaimExposureQuery exposureQuery, ClaimQueryService claimQueryService) {
        this.claimRepository = claimRepository;
        this.claimEventRepository = claimEventRepository;
        this.exposureQuery = exposureQuery;
        this.claimQueryService = claimQueryService;
    }

    /**
     * Order of checks: claim exists (404) -> version matches (409) -> transition allowed (422)
     * -> reason present when required (400) -> zero outstanding for SETTLED/CLOSED (422).
     * Any failure rolls back everything.
     *
     * @return the updated claim details (new status, new version, new allowedTransitions)
     */
    @Transactional
    public ClaimDetailResponse transition(Long claimId, ClaimTransitionRequest request, String actor) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new NotFoundException("Claim " + claimId + " not found"));

        if (!Objects.equals(claim.getVersion(), request.version())) {
            throw new StaleClaimVersionException(claimId, request.version(), claim.getVersion());
        }

        String reason = normalise(request.reason());
        // Every reserve/payment change bumps the claim version, so if the version matched,
        // this outstanding amount is the one the client saw; the flush below re-checks it.
        BigDecimal outstanding = exposureQuery.findByClaimId(claimId).total().outstanding();
        ClaimStatus from = claim.changeStatus(request.targetStatus(), reason, outstanding);

        // Flush now: the UPDATE ... WHERE version = ? runs here, so a concurrent change fails
        // (OptimisticLockingFailureException -> 409) before the event row is written.
        claimRepository.saveAndFlush(claim);
        claimEventRepository.save(ClaimEvent.statusChanged(claimId, from, claim.getStatus(), reason, actor));

        return claimQueryService.get(claimId);
    }

    private static String normalise(String reason) {
        if (reason == null || reason.isBlank()) {
            return null;
        }
        return reason.trim();
    }
}
