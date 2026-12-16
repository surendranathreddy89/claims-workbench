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

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

class ClaimStatusTransitionsTest {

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
        assertThatCode(() -> ClaimStatusTransitions.check(from, to, "some reason")).doesNotThrowAnyException();
    }

    @ParameterizedTest(name = "{0} -> {1} is not allowed")
    @MethodSource("notAllowedTransitions")
    void notAllowedTransitionFails(ClaimStatus from, ClaimStatus to) {
        assertThat(ClaimStatusTransitions.isAllowed(from, to)).isFalse();
        assertThatThrownBy(() -> ClaimStatusTransitions.check(from, to, "some reason"))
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

        assertThatThrownBy(() -> ClaimStatusTransitions.check(from, target, null))
                .isInstanceOf(ReasonRequiredException.class)
                .hasMessageContaining(target.name());
        assertThatThrownBy(() -> ClaimStatusTransitions.check(from, target, "   "))
                .isInstanceOf(ReasonRequiredException.class);
        assertThatCode(() -> ClaimStatusTransitions.check(from, target, "Policy exclusion applies"))
                .doesNotThrowAnyException();
    }

    @Test
    void reasonOptionalForOtherTargets() {
        assertThatCode(() -> ClaimStatusTransitions.check(FNOL, UNDER_REVIEW, null)).doesNotThrowAnyException();
        assertThatCode(() -> ClaimStatusTransitions.check(UNDER_REVIEW, APPROVED, null)).doesNotThrowAnyException();
        assertThatCode(() -> ClaimStatusTransitions.check(SETTLED, CLOSED, "")).doesNotThrowAnyException();
    }

    @Test
    void notAllowedIsReportedBeforeMissingReason() {
        // FNOL -> REJECTED without reason: the transition itself is the problem (422, not 400)
        assertThatThrownBy(() -> ClaimStatusTransitions.check(FNOL, REJECTED, null))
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
        assertThat(AllowedTransition.from(UNDER_REVIEW)).containsExactly(
                new AllowedTransition(AWAITING_INFO, true),
                new AllowedTransition(APPROVED, false),
                new AllowedTransition(REJECTED, true));
    }

    private static ClaimStatus sourceOf(ClaimStatus target) {
        return ALLOWED.stream().filter(p -> p[1] == target).findFirst().orElseThrow()[0];
    }

    private static ClaimStatus[] pair(ClaimStatus from, ClaimStatus to) {
        return new ClaimStatus[] {from, to};
    }
}
