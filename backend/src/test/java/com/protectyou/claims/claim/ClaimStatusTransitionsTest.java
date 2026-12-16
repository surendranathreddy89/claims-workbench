package com.protectyou.claims.claim;

import static com.protectyou.claims.claim.ClaimStatus.APPROVED;
import static com.protectyou.claims.claim.ClaimStatus.AWAITING_INFO;
import static com.protectyou.claims.claim.ClaimStatus.CLOSED;
import static com.protectyou.claims.claim.ClaimStatus.FNOL;
import static com.protectyou.claims.claim.ClaimStatus.IN_REPAIR;
import static com.protectyou.claims.claim.ClaimStatus.REJECTED;
import static com.protectyou.claims.claim.ClaimStatus.REOPENED;
import static com.protectyou.claims.claim.ClaimStatus.SETTLED;
import static com.protectyou.claims.claim.ClaimStatus.UNDER_REVIEW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;

import com.protectyou.claims.common.CurrencyCode;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

class ClaimStatusTransitionsTest {

    private static final BigDecimal ZERO = new BigDecimal("0.00");

    /** The full rule table from the spec, written out independently of the class under test. */
    private static final List<ClaimStatus[]> ALLOWED = List.of(
            pair(FNOL, UNDER_REVIEW),
            pair(UNDER_REVIEW, AWAITING_INFO),
            pair(UNDER_REVIEW, APPROVED),
            pair(UNDER_REVIEW, REJECTED),
            pair(AWAITING_INFO, UNDER_REVIEW),
            pair(APPROVED, IN_REPAIR),
            pair(APPROVED, SETTLED),
            pair(IN_REPAIR, SETTLED),
            pair(SETTLED, CLOSED),
            pair(REJECTED, CLOSED),
            pair(CLOSED, REOPENED),
            pair(REOPENED, UNDER_REVIEW));

    static Stream<Arguments> allowedTransitions() {
        return ALLOWED.stream().map(p -> Arguments.of(p[0], p[1]));
    }

    static Stream<Arguments> notAllowedTransitions() {
        return Stream.of(
                Arguments.of(FNOL, APPROVED),          // skips review
                Arguments.of(FNOL, CLOSED),
                Arguments.of(UNDER_REVIEW, SETTLED),   // must be approved first
                Arguments.of(UNDER_REVIEW, CLOSED),
                Arguments.of(AWAITING_INFO, APPROVED), // must go back to review
                Arguments.of(IN_REPAIR, CLOSED),       // must settle first
                Arguments.of(REJECTED, APPROVED),
                Arguments.of(SETTLED, REOPENED),       // only CLOSED can be reopened
                Arguments.of(CLOSED, UNDER_REVIEW),    // must reopen first
                Arguments.of(REOPENED, APPROVED),
                Arguments.of(APPROVED, FNOL),          // no way back to FNOL
                Arguments.of(UNDER_REVIEW, UNDER_REVIEW));
    }

    @ParameterizedTest(name = "{0} -> {1} is allowed")
    @MethodSource("allowedTransitions")
    void allowedTransitionPasses(ClaimStatus from, ClaimStatus to) {
        assertThat(ClaimStatusTransitions.isAllowed(from, to)).isTrue();
        assertThat(ClaimStatusTransitions.allowedFrom(from)).contains(to);
        assertThatCode(() -> checkNothingOutstanding(from, to, "some reason")).doesNotThrowAnyException();
    }

    @ParameterizedTest(name = "{0} -> {1} is not allowed")
    @MethodSource("notAllowedTransitions")
    void notAllowedTransitionFails(ClaimStatus from, ClaimStatus to) {
        assertThat(ClaimStatusTransitions.isAllowed(from, to)).isFalse();
        assertThatThrownBy(() -> checkNothingOutstanding(from, to, "some reason"))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessage("Status change " + from + " -> " + to + " is not allowed");
    }

    @Test
    void everyPairNotInTheTableIsRejected() {
        int allowedCount = 0;
        for (ClaimStatus from : ClaimStatus.values()) {
            for (ClaimStatus to : ClaimStatus.values()) {
                boolean expected = ALLOWED.stream().anyMatch(p -> p[0] == from && p[1] == to);
                assertThat(ClaimStatusTransitions.isAllowed(from, to))
                        .as("%s -> %s", from, to)
                        .isEqualTo(expected);
                if (expected) {
                    allowedCount++;
                }
            }
        }
        assertThat(allowedCount).isEqualTo(12);
    }

    @ParameterizedTest
    @EnumSource(value = ClaimStatus.class, names = {"REJECTED", "REOPENED", "AWAITING_INFO"})
    void reasonRequiredForSomeTargets(ClaimStatus target) {
        ClaimStatus from = sourceOf(target);
        assertThat(ClaimStatusTransitions.requiresReason(target)).isTrue();

        assertThatThrownBy(() -> checkNothingOutstanding(from, target, null))
                .isInstanceOf(ReasonRequiredException.class)
                .hasMessageContaining(target.name());
        assertThatThrownBy(() -> checkNothingOutstanding(from, target, "   "))
                .isInstanceOf(ReasonRequiredException.class);
        assertThatCode(() -> checkNothingOutstanding(from, target, "Policy exclusion applies"))
                .doesNotThrowAnyException();
    }

    @Test
    void reasonOptionalForOtherTargets() {
        assertThatCode(() -> checkNothingOutstanding(FNOL, UNDER_REVIEW, null)).doesNotThrowAnyException();
        assertThatCode(() -> checkNothingOutstanding(UNDER_REVIEW, APPROVED, null)).doesNotThrowAnyException();
        assertThatCode(() -> checkNothingOutstanding(SETTLED, CLOSED, "")).doesNotThrowAnyException();
    }

    @Test
    void notAllowedIsReportedBeforeMissingReason() {
        // FNOL -> REJECTED without reason: the transition itself is the problem (422, not 400)
        assertThatThrownBy(() -> checkNothingOutstanding(FNOL, REJECTED, null))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    void allowedFromIsReadOnlyAndInEnumOrder() {
        assertThat(ClaimStatusTransitions.allowedFrom(UNDER_REVIEW))
                .containsExactly(AWAITING_INFO, APPROVED, REJECTED);
        assertThat(ClaimStatusTransitions.allowedFrom(APPROVED)).containsExactly(IN_REPAIR, SETTLED);
        assertThatThrownBy(() -> ClaimStatusTransitions.allowedFrom(FNOL).add(CLOSED))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void allowedTransitionDtoCarriesReasonFlag() {
        assertThat(AllowedTransition.from(UNDER_REVIEW, ZERO, CurrencyCode.SGD)).containsExactly(
                new AllowedTransition(AWAITING_INFO, true, null),
                new AllowedTransition(APPROVED, false, null),
                new AllowedTransition(REJECTED, true, null));
    }

    // ------------------------------------------------------------------ settle / close rule

    @ParameterizedTest(name = "{0} -> {1} blocked while reserve is outstanding")
    @MethodSource("transitionsNeedingZeroOutstanding")
    void settleAndCloseNeedZeroOutstanding(ClaimStatus from, ClaimStatus to) {
        assertThat(ClaimStatusTransitions.requiresZeroOutstanding(to)).isTrue();

        assertThatThrownBy(() -> ClaimStatusTransitions.check(from, to, null, new BigDecimal("0.01"), CurrencyCode.SGD))
                .isInstanceOf(OutstandingReserveException.class)
                .hasMessageContaining("only move to " + to + " when total outstanding is 0")
                .hasMessageContaining("SGD 0.01");
        assertThatCode(() -> ClaimStatusTransitions.check(from, to, null, new BigDecimal("0.00"), CurrencyCode.SGD))
                .doesNotThrowAnyException();
    }

    static Stream<Arguments> transitionsNeedingZeroOutstanding() {
        return Stream.of(
                Arguments.of(APPROVED, SETTLED),
                Arguments.of(IN_REPAIR, SETTLED),
                Arguments.of(SETTLED, CLOSED),
                Arguments.of(REJECTED, CLOSED));
    }

    @Test
    void claim27CannotSettleWithReserveOutstanding() {
        // Claim 27: APPROVED total loss, INDEMNITY reserve PHP 1,180,000.00, nothing paid
        BigDecimal outstanding = new BigDecimal("1180000.00");

        assertThatThrownBy(() -> ClaimStatusTransitions.check(APPROVED, SETTLED, null, outstanding, CurrencyCode.PHP))
                .isInstanceOf(OutstandingReserveException.class)
                .hasMessage("Claim can only move to SETTLED when total outstanding is 0. "
                        + "Outstanding now: PHP 1,180,000.00. Pay or release the remaining reserve first.");
    }

    @Test
    void otherTargetsIgnoreOutstanding() {
        assertThatCode(() -> ClaimStatusTransitions.check(APPROVED, IN_REPAIR, null,
                new BigDecimal("1180000.00"), CurrencyCode.PHP)).doesNotThrowAnyException();
        assertThatCode(() -> ClaimStatusTransitions.check(CLOSED, REOPENED, "new damage",
                new BigDecimal("500.00"), CurrencyCode.PHP)).doesNotThrowAnyException();
    }

    @Test
    void allowedTransitionsShowWhySettleIsBlocked() {
        List<AllowedTransition> transitions =
                AllowedTransition.from(APPROVED, new BigDecimal("1180000.00"), CurrencyCode.PHP);

        assertThat(transitions).extracting(AllowedTransition::targetStatus).containsExactly(IN_REPAIR, SETTLED);
        assertThat(transitions.get(0).blockedReason()).isNull();
        assertThat(transitions.get(1).blockedReason()).contains("PHP 1,180,000.00");
    }

    private static void checkNothingOutstanding(ClaimStatus from, ClaimStatus to, String reason) {
        ClaimStatusTransitions.check(from, to, reason, ZERO, CurrencyCode.SGD);
    }

    private static ClaimStatus sourceOf(ClaimStatus target) {
        return ALLOWED.stream().filter(p -> p[1] == target).findFirst().orElseThrow()[0];
    }

    private static ClaimStatus[] pair(ClaimStatus from, ClaimStatus to) {
        return new ClaimStatus[] {from, to};
    }
}
