package com.protectyou.claims.claim;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;

import com.protectyou.claims.common.CurrencyCode;
import com.protectyou.claims.common.NotFoundException;
import com.protectyou.claims.common.UnprocessableEntityException;
import com.protectyou.claims.reserve.ClaimExposure;
import com.protectyou.claims.reserve.ClaimExposureQuery;
import com.protectyou.claims.reserve.Payment;
import com.protectyou.claims.reserve.PaymentRepository;
import com.protectyou.claims.reserve.Reserve;
import com.protectyou.claims.reserve.ReserveCategory;
import com.protectyou.claims.reserve.ReserveRepository;

/** The test claim is a Singapore motor claim (SGD) on a policy with an 85,000.00 coverage limit. */
class ClaimFinancialServiceTest {

    private static final Long CLAIM_ID = 2L;
    private static final Long VERSION = 4L;
    private static final LocalDate PAID_DATE = LocalDate.of(2026, 12, 10);

    private ClaimRepository claimRepository;
    private ClaimEventRepository claimEventRepository;
    private ReserveRepository reserveRepository;
    private PaymentRepository paymentRepository;
    private ClaimExposureQuery exposureQuery;
    private ClaimFinancialService service;

    @BeforeEach
    void setUp() {
        claimRepository = mock(ClaimRepository.class);
        claimEventRepository = mock(ClaimEventRepository.class);
        reserveRepository = mock(ReserveRepository.class);
        paymentRepository = mock(PaymentRepository.class);
        exposureQuery = mock(ClaimExposureQuery.class);
        service = new ClaimFinancialService(claimRepository, claimEventRepository, reserveRepository,
                paymentRepository, exposureQuery, mock(ClaimQueryService.class));

        Claim claim = ClaimTestData.claimIn(ClaimStatus.APPROVED, CLAIM_ID, VERSION + 1);
        when(claimRepository.incrementVersion(CLAIM_ID, VERSION)).thenReturn(1);
        when(claimRepository.findDetailById(CLAIM_ID)).thenReturn(Optional.of(claim));
        // INDEMNITY outstanding 8,450.00, EXPENSE outstanding 450.00, nothing paid yet
        when(exposureQuery.findByClaimId(CLAIM_ID)).thenReturn(exposure("8450.00", "450.00"));
    }

    // ------------------------------------------------------------------ payments

    @Test
    void paymentReducesReserveOfSameCategory() {
        service.recordPayment(CLAIM_ID, payment(ReserveCategory.INDEMNITY, "3000"), "adj-001");

        ArgumentCaptor<Payment> payment = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(payment.capture());
        assertThat(payment.getValue().getCategory()).isEqualTo(ReserveCategory.INDEMNITY);
        assertThat(payment.getValue().getAmount()).isEqualTo(new BigDecimal("3000.00"));
        assertThat(payment.getValue().getCurrency()).isEqualTo(CurrencyCode.SGD);
        assertThat(payment.getValue().getPaidDate()).isEqualTo(PAID_DATE);

        // New snapshot: 8,450.00 - 3,000.00 = 5,450.00. EXPENSE is untouched.
        Reserve reserve = savedReserve();
        assertThat(reserve.getCategory()).isEqualTo(ReserveCategory.INDEMNITY);
        assertThat(reserve.getAmount()).isEqualTo(new BigDecimal("5450.00"));
        assertThat(reserve.getCurrency()).isEqualTo(CurrencyCode.SGD);
        assertThat(reserve.getReason()).isEqualTo("Reduced after payment of SGD 3,000.00");
        assertThat(reserve.getCreatedBy()).isEqualTo("adj-001");

        List<ClaimEvent> events = savedEvents(2);
        assertThat(events).extracting(ClaimEvent::getEventType)
                .containsExactly(ClaimEventType.PAYMENT_RECORDED, ClaimEventType.RESERVE_ADJUSTED);
        assertThat(events.get(0).getDetails()).isEqualTo("INDEMNITY payment of SGD 3,000.00 on 2026-12-10");
        assertThat(events.get(1).getDetails())
                .isEqualTo("INDEMNITY reserve set to SGD 5,450.00 - Reduced after payment of SGD 3,000.00");
        assertThat(events).extracting(ClaimEvent::getActor).containsOnly("adj-001");
    }

    @Test
    void paymentOfFullOutstandingLeavesZeroReserve() {
        service.recordPayment(CLAIM_ID, payment(ReserveCategory.EXPENSE, "450.00"), "adj-001");

        Reserve reserve = savedReserve();
        assertThat(reserve.getCategory()).isEqualTo(ReserveCategory.EXPENSE);
        assertThat(reserve.getAmount()).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    void paymentMoreThanOutstandingIsRejectedAndWritesNothing() {
        assertThatThrownBy(() -> service.recordPayment(CLAIM_ID, payment(ReserveCategory.EXPENSE, "450.01"), "adj-001"))
                .isInstanceOf(UnprocessableEntityException.class)
                .hasMessage("Payment of SGD 450.01 is more than the outstanding EXPENSE reserve of SGD 450.00. "
                        + "Increase the reserve first.");

        verify(paymentRepository, never()).save(any());
        verify(reserveRepository, never()).save(any());
        verify(claimEventRepository, never()).save(any());
    }

    @Test
    void reducedOutstandingNeverGoesBelowZero() {
        assertThat(ClaimFinancialService.reducedOutstanding(new BigDecimal("100.00"), new BigDecimal("40.00")))
                .isEqualTo(new BigDecimal("60.00"));
        assertThat(ClaimFinancialService.reducedOutstanding(new BigDecimal("100.00"), new BigDecimal("150.00")))
                .isEqualTo(new BigDecimal("0.00"));
    }

    // ------------------------------------------------------------------ reserves

    @Test
    void reserveAdjustmentSavesSnapshotAndEvent() {
        service.adjustReserve(CLAIM_ID, reserve(ReserveCategory.INDEMNITY, "9100.5", " Extra panel damage "), "adj-002");

        Reserve reserve = savedReserve();
        assertThat(reserve.getAmount()).isEqualTo(new BigDecimal("9100.50"));
        assertThat(reserve.getCurrency()).isEqualTo(CurrencyCode.SGD);
        assertThat(reserve.getReason()).isEqualTo("Extra panel damage");

        ClaimEvent event = savedEvents(1).get(0);
        assertThat(event.getEventType()).isEqualTo(ClaimEventType.RESERVE_ADJUSTED);
        assertThat(event.getDetails()).isEqualTo("INDEMNITY reserve set to SGD 9,100.50 - Extra panel damage");
        assertThat(event.getActor()).isEqualTo("adj-002");
    }

    @Test
    void reserveUpToCoverageLimitIsAllowed() {
        // 84,550.00 INDEMNITY + 450.00 EXPENSE = exactly the 85,000.00 limit
        service.adjustReserve(CLAIM_ID, reserve(ReserveCategory.INDEMNITY, "84550.00", "Total loss"), "adj-001");

        assertThat(savedReserve().getAmount()).isEqualTo(new BigDecimal("84550.00"));
    }

    @Test
    void reserveAboveCoverageLimitIsRejected() {
        // 84,550.01 INDEMNITY + 450.00 EXPENSE = 85,000.01 > 85,000.00 (nothing paid)
        assertThatThrownBy(() -> service.adjustReserve(CLAIM_ID,
                reserve(ReserveCategory.INDEMNITY, "84550.01", "Total loss"), "adj-001"))
                .isInstanceOf(CoverageLimitExceededException.class)
                .hasMessage("Incurred would be SGD 85,000.01 (paid SGD 0.00 + outstanding SGD 85,000.01), "
                        + "above the policy coverage limit of SGD 85,000.00");

        verify(reserveRepository, never()).save(any());
        verify(claimEventRepository, never()).save(any());
    }

    @Test
    void coverageLimitCountsPaidAmounts() {
        // 30,000.00 already paid: 30,000.00 + 54,550.01 + 450.00 = 85,000.01, although outstanding is only 55,000.01
        when(exposureQuery.findByClaimId(CLAIM_ID))
                .thenReturn(new ClaimExposure(new BigDecimal("8450.00"), new BigDecimal("450.00"),
                        new BigDecimal("30000.00"), new BigDecimal("0.00")));

        assertThatThrownBy(() -> service.adjustReserve(CLAIM_ID,
                reserve(ReserveCategory.INDEMNITY, "54550.01", "Total loss"), "adj-001"))
                .isInstanceOf(CoverageLimitExceededException.class)
                .hasMessage("Incurred would be SGD 85,000.01 (paid SGD 30,000.00 + outstanding SGD 55,000.01), "
                        + "above the policy coverage limit of SGD 85,000.00");
        verify(reserveRepository, never()).save(any());

        service.adjustReserve(CLAIM_ID, reserve(ReserveCategory.INDEMNITY, "54550.00", "Total loss"), "adj-001");
        assertThat(savedReserve().getAmount()).isEqualTo(new BigDecimal("54550.00"));
    }

    // ------------------------------------------------------------------ finished claims

    @ParameterizedTest
    @EnumSource(value = ClaimStatus.class, names = {"SETTLED", "CLOSED", "REJECTED"})
    void reserveOnFinishedClaimIsRejectedAndWritesNothing(ClaimStatus status) {
        claimIs(status);

        assertThatThrownBy(() -> service.adjustReserve(CLAIM_ID,
                reserve(ReserveCategory.INDEMNITY, "100.00", "Late invoice"), "adj-001"))
                .isInstanceOf(FinancialChangeNotAllowedException.class)
                .hasMessage("Claim is " + status + ", reserves and payments are not allowed");

        verify(reserveRepository, never()).save(any());
        verify(claimEventRepository, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(value = ClaimStatus.class, names = {"SETTLED", "CLOSED", "REJECTED"})
    void paymentOnFinishedClaimIsRejectedAndWritesNothing(ClaimStatus status) {
        claimIs(status);

        assertThatThrownBy(() -> service.recordPayment(CLAIM_ID, payment(ReserveCategory.INDEMNITY, "100.00"), "adj-001"))
                .isInstanceOf(FinancialChangeNotAllowedException.class)
                .hasMessage("Claim is " + status + ", reserves and payments are not allowed");

        verify(paymentRepository, never()).save(any());
        verify(reserveRepository, never()).save(any());
        verify(claimEventRepository, never()).save(any());
    }

    @Test
    void reopenedClaimAllowsReservesAgain() {
        claimIs(ClaimStatus.REOPENED);

        service.adjustReserve(CLAIM_ID, reserve(ReserveCategory.INDEMNITY, "2500.00", "Hidden damage found"), "adj-001");

        assertThat(savedReserve().getAmount()).isEqualTo(new BigDecimal("2500.00"));
    }

    // ------------------------------------------------------------------ version / not found

    @Test
    void staleVersionIsConflictAndWritesNothing() {
        when(claimRepository.incrementVersion(CLAIM_ID, 3L)).thenReturn(0);
        when(claimRepository.findById(CLAIM_ID)).thenReturn(Optional.of(ClaimTestData.claim(CLAIM_ID, 5L)));

        PaymentRequest stale = new PaymentRequest(ReserveCategory.INDEMNITY, new BigDecimal("10"), PAID_DATE, 3L);
        assertThatThrownBy(() -> service.recordPayment(CLAIM_ID, stale, "adj-001"))
                .isInstanceOf(StaleClaimVersionException.class)
                .satisfies(ex -> assertThat(((StaleClaimVersionException) ex).getProperties())
                        .containsEntry("requestVersion", 3L)
                        .containsEntry("currentVersion", 5L));

        verify(paymentRepository, never()).save(any());
        verify(reserveRepository, never()).save(any());
    }

    @Test
    void unknownClaimIsNotFound() {
        when(claimRepository.incrementVersion(99L, 0L)).thenReturn(0);
        when(claimRepository.findById(99L)).thenReturn(Optional.empty());

        ReserveAdjustmentRequest request =
                new ReserveAdjustmentRequest(ReserveCategory.INDEMNITY, BigDecimal.ONE, "x", 0L);
        assertThatThrownBy(() -> service.adjustReserve(99L, request, "adj-001"))
                .isInstanceOf(NotFoundException.class);
    }

    // ------------------------------------------------------------------ helpers

    private void claimIs(ClaimStatus status) {
        when(claimRepository.findDetailById(CLAIM_ID))
                .thenReturn(Optional.of(ClaimTestData.claimIn(status, CLAIM_ID, VERSION + 1)));
    }

    private static ClaimExposure exposure(String indemnityOutstanding, String expenseOutstanding) {
        return new ClaimExposure(new BigDecimal(indemnityOutstanding), new BigDecimal(expenseOutstanding),
                new BigDecimal("0.00"), new BigDecimal("0.00"));
    }

    private static PaymentRequest payment(ReserveCategory category, String amount) {
        return new PaymentRequest(category, new BigDecimal(amount), PAID_DATE, VERSION);
    }

    private static ReserveAdjustmentRequest reserve(ReserveCategory category, String amount, String reason) {
        return new ReserveAdjustmentRequest(category, new BigDecimal(amount), reason, VERSION);
    }

    private Reserve savedReserve() {
        ArgumentCaptor<Reserve> captor = ArgumentCaptor.forClass(Reserve.class);
        verify(reserveRepository).save(captor.capture());
        return captor.getValue();
    }

    private List<ClaimEvent> savedEvents(int expected) {
        ArgumentCaptor<ClaimEvent> captor = ArgumentCaptor.forClass(ClaimEvent.class);
        verify(claimEventRepository, times(expected)).save(captor.capture());
        return captor.getAllValues();
    }
}
