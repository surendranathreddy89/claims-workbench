package com.protectyou.claims.claim;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.protectyou.claims.common.NotFoundException;
import com.protectyou.claims.common.PageResponse;
import com.protectyou.claims.party.Party;
import com.protectyou.claims.policy.Policy;
import com.protectyou.claims.reserve.ClaimExposure;
import com.protectyou.claims.reserve.ClaimExposureQuery;
import com.protectyou.claims.reserve.ExposureAmounts;

/**
 * Read side for adjusters. One read-only transaction per call, so count, page and
 * exposure all see the same snapshot (MySQL REPEATABLE READ).
 */
@Service
@Transactional(readOnly = true)
public class ClaimQueryService {

    private final ClaimListQuery listQuery;
    private final ClaimRepository claimRepository;
    private final ClaimEventRepository claimEventRepository;
    private final ClaimExposureQuery exposureQuery;
    private final Clock clock;

    public ClaimQueryService(ClaimListQuery listQuery, ClaimRepository claimRepository,
                             ClaimEventRepository claimEventRepository, ClaimExposureQuery exposureQuery,
                             Clock clock) {
        this.listQuery = listQuery;
        this.claimRepository = claimRepository;
        this.claimEventRepository = claimEventRepository;
        this.exposureQuery = exposureQuery;
        this.clock = clock;
    }

    /** Queries: 1 count + 1 page + 1 exposure for the whole page (no N+1). */
    public PageResponse<ClaimSummaryResponse> list(ClaimFilter filter, int page, int size) {
        long total = listQuery.count(filter);
        long offset = (long) page * size;
        if (offset >= total) {
            return PageResponse.of(List.of(), page, size, total);
        }

        List<ClaimListQuery.Row> rows = listQuery.findPage(filter, size, offset);
        Map<Long, ClaimExposure> exposures = exposureQuery.findByClaimIds(
                rows.stream().map(ClaimListQuery.Row::id).collect(Collectors.toList()));
        LocalDate today = LocalDate.now(clock);

        List<ClaimSummaryResponse> content = rows.stream().map(row -> {
            ExposureAmounts amounts = exposures.getOrDefault(row.id(), ClaimExposure.NONE).total();
            return new ClaimSummaryResponse(
                    row.id(),
                    row.claimNumber(),
                    row.claimantName(),
                    row.type(),
                    row.market(),
                    row.status(),
                    row.priority(),
                    daysOpen(row.reportedDate(), row.closedDate(), today),
                    amounts.outstanding(),
                    amounts.paid(),
                    amounts.incurred(),
                    row.market().currency());
        }).collect(Collectors.toList());

        return PageResponse.of(content, page, size, total);
    }

    public ClaimDetailResponse get(Long id) {
        Claim claim = claimRepository.findDetailById(id)
                .orElseThrow(() -> new NotFoundException("Claim " + id + " not found"));
        ClaimExposure exposure = exposureQuery.findByClaimId(id);

        LocalDate closedDate = null;
        if (claim.getStatus() == ClaimStatus.CLOSED) {
            closedDate = claimEventRepository
                    .findFirstByClaimIdAndEventTypeAndToStatusOrderByCreatedAtDescIdDesc(
                            id, ClaimEventType.STATUS_CHANGED, ClaimStatus.CLOSED)
                    .map(event -> LocalDate.ofInstant(event.getCreatedAt(), ZoneOffset.UTC))
                    .orElse(null);
        }

        Policy policy = claim.getPolicy();
        Party claimant = claim.getClaimant();
        return new ClaimDetailResponse(
                claim.getId(),
                claim.getClaimNumber(),
                claim.getType(),
                claim.getMarket(),
                claim.getStatus(),
                claim.getPriority(),
                claim.getLossDate(),
                claim.getReportedDate(),
                daysOpen(claim.getReportedDate(), closedDate, LocalDate.now(clock)),
                claim.getAssignedAdjuster(),
                claim.getDescription(),
                claim.getMarket().currency(),
                new ClaimDetailResponse.PolicySummary(
                        policy.getId(),
                        policy.getPolicyNumber(),
                        policy.getProduct(),
                        policy.getCoverageLimit(),
                        policy.getExcess(),
                        policy.getCurrency()),
                new ClaimDetailResponse.ClaimantSummary(
                        claimant.getId(),
                        claimant.getName(),
                        claimant.getEmail(),
                        claimant.getPhone()),
                new ClaimDetailResponse.Exposure(exposure.indemnity(), exposure.expense(), exposure.total()),
                AllowedTransition.from(claim.getStatus(), exposure.total().outstanding(), claim.getMarket().currency()),
                ClaimFinancialRules.financialChangesBlockedReason(claim.getStatus()),
                claim.getVersion(),
                claim.getCreatedAt(),
                claim.getUpdatedAt());
    }

    /** All audit events of a claim, newest first. */
    public List<ClaimEventResponse> timeline(Long claimId) {
        if (!claimRepository.existsById(claimId)) {
            throw new NotFoundException("Claim " + claimId + " not found");
        }
        return claimEventRepository.findByClaimIdOrderByCreatedAtDescIdDesc(claimId).stream()
                .map(ClaimEventResponse::from)
                .collect(Collectors.toList());
    }

    /**
     * Days from reported date until today, or until the close date for CLOSED claims
     * (so a closed claim stops ageing). Never negative.
     */
    static long daysOpen(LocalDate reportedDate, LocalDate closedDate, LocalDate today) {
        LocalDate end = closedDate != null ? closedDate : today;
        return Math.max(0, ChronoUnit.DAYS.between(reportedDate, end));
    }
}
