package com.protectyou.claims.claim;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.protectyou.claims.common.CurrencyCode;
import com.protectyou.claims.common.MoneyFormat;
import com.protectyou.claims.common.NotFoundException;
import com.protectyou.claims.common.UnprocessableEntityException;
import com.protectyou.claims.reserve.ClaimExposure;
import com.protectyou.claims.reserve.ClaimExposureQuery;
import com.protectyou.claims.reserve.Payment;
import com.protectyou.claims.reserve.PaymentRepository;
import com.protectyou.claims.reserve.Reserve;
import com.protectyou.claims.reserve.ReserveCategory;
import com.protectyou.claims.reserve.ReserveRepository;

/**
 * Reserve adjustments and payments on a claim. Lives in the claim package because the claim
 * is the consistency boundary: every change bumps the claim version (other adjusters get 409)
 * and writes claim_event rows, all in one transaction.
 */
@Service
public class ClaimFinancialService {

    private final ClaimRepository claimRepository;
    private final ClaimEventRepository claimEventRepository;
    private final ReserveRepository reserveRepository;
    private final PaymentRepository paymentRepository;
    private final ClaimExposureQuery exposureQuery;
    private final ClaimQueryService claimQueryService;

    public ClaimFinancialService(ClaimRepository claimRepository, ClaimEventRepository claimEventRepository,
                                 ReserveRepository reserveRepository, PaymentRepository paymentRepository,
                                 ClaimExposureQuery exposureQuery, ClaimQueryService claimQueryService) {
        this.claimRepository = claimRepository;
        this.claimEventRepository = claimEventRepository;
        this.reserveRepository = reserveRepository;
        this.paymentRepository = paymentRepository;
        this.exposureQuery = exposureQuery;
        this.claimQueryService = claimQueryService;
    }

    /**
     * Sets the outstanding reserve of one category to request.amount (snapshot row).
     * 422 if INDEMNITY + EXPENSE outstanding would exceed the policy coverage limit.
     */
    @Transactional
    public ClaimDetailResponse adjustReserve(Long claimId, ReserveAdjustmentRequest request, String actor) {
        Claim claim = lockForChange(claimId, request.version());
        CurrencyCode currency = claim.getMarket().currency();
        ReserveCategory category = request.category();
        BigDecimal newAmount = money(request.amount());

        ClaimExposure exposure = exposureQuery.findByClaimId(claimId);
        BigDecimal newTotalOutstanding = newAmount.add(outstanding(exposure, other(category)));
        BigDecimal coverageLimit = claim.getPolicy().getCoverageLimit();
        if (newTotalOutstanding.compareTo(coverageLimit) > 0) {
            Map<String, Object> properties = new LinkedHashMap<>();
            properties.put("newTotalOutstanding", newTotalOutstanding);
            properties.put("coverageLimit", coverageLimit);
            properties.put("currency", currency);
            throw new UnprocessableEntityException(
                    "Total outstanding would be " + MoneyFormat.format(currency, newTotalOutstanding)
                            + ", above the policy coverage limit of " + MoneyFormat.format(currency, coverageLimit),
                    properties);
        }

        String reason = request.reason().trim();
        reserveRepository.save(new Reserve(claimId, category, newAmount, currency, reason, actor));
        claimEventRepository.save(ClaimEvent.of(claimId, ClaimEventType.RESERVE_ADJUSTED,
                reserveDetails(category, currency, newAmount, reason), actor));

        return claimQueryService.get(claimId);
    }

    /**
     * Records a payment and lowers the reserve of the same category by the paid amount
     * (new snapshot row), so the money is not counted as both paid and outstanding.
     * 422 if the amount is more than the outstanding reserve of that category.
     */
    @Transactional
    public ClaimDetailResponse recordPayment(Long claimId, PaymentRequest request, String actor) {
        Claim claim = lockForChange(claimId, request.version());
        CurrencyCode currency = claim.getMarket().currency();
        ReserveCategory category = request.category();
        BigDecimal amount = money(request.amount());

        BigDecimal outstanding = outstanding(exposureQuery.findByClaimId(claimId), category);
        if (amount.compareTo(outstanding) > 0) {
            Map<String, Object> properties = new LinkedHashMap<>();
            properties.put("category", category);
            properties.put("amount", amount);
            properties.put("outstanding", outstanding);
            properties.put("currency", currency);
            throw new UnprocessableEntityException(
                    "Payment of " + MoneyFormat.format(currency, amount) + " is more than the outstanding "
                            + category + " reserve of " + MoneyFormat.format(currency, outstanding)
                            + ". Increase the reserve first.",
                    properties);
        }

        paymentRepository.save(new Payment(claimId, category, amount, currency, request.paidDate()));
        claimEventRepository.save(ClaimEvent.of(claimId, ClaimEventType.PAYMENT_RECORDED,
                category + " payment of " + MoneyFormat.format(currency, amount) + " on " + request.paidDate(),
                actor));

        BigDecimal newOutstanding = reducedOutstanding(outstanding, amount);
        String reason = "Reduced after payment of " + MoneyFormat.format(currency, amount);
        reserveRepository.save(new Reserve(claimId, category, newOutstanding, currency, reason, actor));
        claimEventRepository.save(ClaimEvent.of(claimId, ClaimEventType.RESERVE_ADJUSTED,
                reserveDetails(category, currency, newOutstanding, reason), actor));

        return claimQueryService.get(claimId);
    }

    /** old outstanding - paid, never below 0. */
    static BigDecimal reducedOutstanding(BigDecimal outstanding, BigDecimal paid) {
        BigDecimal result = outstanding.subtract(paid);
        return result.signum() < 0 ? BigDecimal.ZERO.setScale(2) : result;
    }

    /**
     * Version check + bump + row lock in one UPDATE (see ClaimRepository.incrementVersion).
     * 404 if the claim does not exist, 409 if the version is stale.
     */
    private Claim lockForChange(Long claimId, Long version) {
        if (claimRepository.incrementVersion(claimId, version) == 0) {
            Long current = claimRepository.findById(claimId)
                    .map(Claim::getVersion)
                    .orElseThrow(() -> new NotFoundException("Claim " + claimId + " not found"));
            throw new StaleClaimVersionException(claimId, version, current);
        }
        return claimRepository.findDetailById(claimId)
                .orElseThrow(() -> new NotFoundException("Claim " + claimId + " not found"));
    }

    private static BigDecimal outstanding(ClaimExposure exposure, ReserveCategory category) {
        return category == ReserveCategory.INDEMNITY ? exposure.indemnityOutstanding() : exposure.expenseOutstanding();
    }

    private static ReserveCategory other(ReserveCategory category) {
        return category == ReserveCategory.INDEMNITY ? ReserveCategory.EXPENSE : ReserveCategory.INDEMNITY;
    }

    /** Request amounts are validated to at most 2 decimals, so this never rounds. */
    private static BigDecimal money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.UNNECESSARY);
    }

    /** Same wording as the seed data: "INDEMNITY reserve set to SGD 8,450.00 - reason". */
    private static String reserveDetails(ReserveCategory category, CurrencyCode currency, BigDecimal amount,
                                         String reason) {
        return category + " reserve set to " + MoneyFormat.format(currency, amount) + " - " + reason;
    }
}
