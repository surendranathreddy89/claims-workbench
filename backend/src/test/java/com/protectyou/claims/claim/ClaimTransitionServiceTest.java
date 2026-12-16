package com.protectyou.claims.claim;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.protectyou.claims.common.ConflictException;
import com.protectyou.claims.common.NotFoundException;
import com.protectyou.claims.reserve.ClaimExposure;
import com.protectyou.claims.reserve.ClaimExposureQuery;

class ClaimTransitionServiceTest {

    private ClaimRepository claimRepository;
    private ClaimEventRepository claimEventRepository;
    private ClaimQueryService claimQueryService;
    private ClaimExposureQuery exposureQuery;
    private ClaimTransitionService service;

    @BeforeEach
    void setUp() {
        claimRepository = mock(ClaimRepository.class);
        claimEventRepository = mock(ClaimEventRepository.class);
        claimQueryService = mock(ClaimQueryService.class);
        exposureQuery = mock(ClaimExposureQuery.class);
        when(exposureQuery.findByClaimId(any())).thenReturn(ClaimExposure.NONE);
        service = new ClaimTransitionService(claimRepository, claimEventRepository, exposureQuery, claimQueryService);
    }

    @Test
    void settleWithOutstandingReserveIsRejectedAndWritesNothing() {
        Claim claim = ClaimTestData.claimIn(ClaimStatus.APPROVED, 27L, 2L);
        when(claimRepository.findById(27L)).thenReturn(Optional.of(claim));
        when(exposureQuery.findByClaimId(27L)).thenReturn(new ClaimExposure(
                new BigDecimal("1180000.00"), new BigDecimal("0.00"), new BigDecimal("0.00"), new BigDecimal("0.00")));

        assertThatThrownBy(() -> service.transition(27L,
                new ClaimTransitionRequest(ClaimStatus.SETTLED, null, 2L), "adj-001"))
                .isInstanceOf(OutstandingReserveException.class)
                .hasMessageContaining("when total outstanding is 0");

        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.APPROVED);
        verify(claimRepository, never()).saveAndFlush(any());
        verify(claimEventRepository, never()).save(any());
    }

    @Test
    void settleWithNothingOutstandingSucceeds() {
        Claim claim = ClaimTestData.claimIn(ClaimStatus.APPROVED, 27L, 2L);
        when(claimRepository.findById(27L)).thenReturn(Optional.of(claim));

        service.transition(27L, new ClaimTransitionRequest(ClaimStatus.SETTLED, null, 2L), "adj-001");

        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.SETTLED);
        verify(claimEventRepository).save(any());
    }

    @Test
    void successUpdatesClaimAndWritesStatusChangedEvent() {
        Claim claim = ClaimTestData.claimIn(ClaimStatus.UNDER_REVIEW, 3L, 5L);
        when(claimRepository.findById(3L)).thenReturn(Optional.of(claim));

        service.transition(3L, new ClaimTransitionRequest(ClaimStatus.REJECTED, "  Policy exclusion  ", 5L), "adj-002");

        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.REJECTED);
        verify(claimRepository).saveAndFlush(claim);

        ArgumentCaptor<ClaimEvent> event = ArgumentCaptor.forClass(ClaimEvent.class);
        verify(claimEventRepository).save(event.capture());
        assertThat(event.getValue().getClaimId()).isEqualTo(3L);
        assertThat(event.getValue().getEventType()).isEqualTo(ClaimEventType.STATUS_CHANGED);
        assertThat(event.getValue().getFromStatus()).isEqualTo(ClaimStatus.UNDER_REVIEW);
        assertThat(event.getValue().getToStatus()).isEqualTo(ClaimStatus.REJECTED);
        assertThat(event.getValue().getDetails()).isEqualTo("Policy exclusion");
        assertThat(event.getValue().getActor()).isEqualTo("adj-002");
        verify(claimQueryService).get(3L);
    }

    @Test
    void staleVersionIsConflictAndChangesNothing() {
        Claim claim = ClaimTestData.claimIn(ClaimStatus.UNDER_REVIEW, 3L, 5L);
        when(claimRepository.findById(3L)).thenReturn(Optional.of(claim));

        assertThatThrownBy(() -> service.transition(3L,
                new ClaimTransitionRequest(ClaimStatus.APPROVED, null, 4L), "adj-002"))
                .isInstanceOf(ConflictException.class)
                .satisfies(ex -> assertThat(((ConflictException) ex).getProperties())
                        .containsEntry("requestVersion", 4L)
                        .containsEntry("currentVersion", 5L));

        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.UNDER_REVIEW);
        verify(claimRepository, never()).saveAndFlush(any());
        verify(claimEventRepository, never()).save(any());
    }

    @Test
    void notAllowedTransitionWritesNothing() {
        Claim claim = ClaimTestData.claim(3L, 0L);   // FNOL
        when(claimRepository.findById(3L)).thenReturn(Optional.of(claim));

        assertThatThrownBy(() -> service.transition(3L,
                new ClaimTransitionRequest(ClaimStatus.SETTLED, null, 0L), "adj-001"))
                .isInstanceOf(InvalidStatusTransitionException.class);

        verify(claimRepository, never()).saveAndFlush(any());
        verify(claimEventRepository, never()).save(any());
    }

    @Test
    void missingReasonWritesNothing() {
        Claim claim = ClaimTestData.claimIn(ClaimStatus.UNDER_REVIEW, 3L, 1L);
        when(claimRepository.findById(3L)).thenReturn(Optional.of(claim));

        assertThatThrownBy(() -> service.transition(3L,
                new ClaimTransitionRequest(ClaimStatus.AWAITING_INFO, " ", 1L), "adj-001"))
                .isInstanceOf(ReasonRequiredException.class);

        verify(claimEventRepository, never()).save(any());
    }

    @Test
    void unknownClaimIsNotFound() {
        when(claimRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.transition(99L,
                new ClaimTransitionRequest(ClaimStatus.UNDER_REVIEW, null, 0L), "adj-001"))
                .isInstanceOf(NotFoundException.class);
    }
}
