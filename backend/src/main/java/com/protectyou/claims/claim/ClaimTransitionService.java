package com.protectyou.claims.claim;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.protectyou.claims.common.ConflictException;
import com.protectyou.claims.common.NotFoundException;

/** Changes claim status and writes the STATUS_CHANGED audit event in ONE transaction. */
@Service
public class ClaimTransitionService {

    private final ClaimRepository claimRepository;
    private final ClaimEventRepository claimEventRepository;
    private final ClaimQueryService claimQueryService;

    public ClaimTransitionService(ClaimRepository claimRepository, ClaimEventRepository claimEventRepository,
                                  ClaimQueryService claimQueryService) {
        this.claimRepository = claimRepository;
        this.claimEventRepository = claimEventRepository;
        this.claimQueryService = claimQueryService;
    }

    /**
     * Order of checks: claim exists (404) -> version matches (409) -> transition allowed (422)
     * -> reason present when required (400). Any failure rolls back everything.
     *
     * @return the updated claim details (new status, new version, new allowedTransitions)
     */
    @Transactional
    public ClaimDetailResponse transition(Long claimId, ClaimTransitionRequest request, String actor) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new NotFoundException("Claim " + claimId + " not found"));

        if (!Objects.equals(claim.getVersion(), request.version())) {
            Map<String, Object> properties = new LinkedHashMap<>();
            properties.put("requestVersion", request.version());
            properties.put("currentVersion", claim.getVersion());
            throw new ConflictException(
                    "Claim " + claimId + " was changed by someone else. Reload and try again.", properties);
        }

        String reason = normalise(request.reason());
        ClaimStatus from = claim.changeStatus(request.targetStatus(), reason);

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
