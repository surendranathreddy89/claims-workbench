package com.protectyou.claims.claim;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.protectyou.claims.common.BadRequestException;

class ClaimFilterTest {

    @Test
    void assigneeMeUsesHeader() {
        ClaimFilter filter = ClaimFilter.of(null, null, null, null, "me", " adj-001 ");

        assertThat(filter.assignedAdjuster()).isEqualTo("adj-001");
        assertThat(filter.unassignedOnly()).isFalse();
    }

    @Test
    void assigneeMeWithoutHeaderIsBadRequest() {
        assertThatThrownBy(() -> ClaimFilter.of(null, null, null, null, "me", null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("X-Adjuster-Id");
    }

    @Test
    void assigneeUnassigned() {
        ClaimFilter filter = ClaimFilter.of(null, null, null, null, "unassigned", "adj-001");

        assertThat(filter.assignedAdjuster()).isNull();
        assertThat(filter.unassignedOnly()).isTrue();
    }

    @Test
    void explicitAdjusterIdAndNoFilters() {
        assertThat(ClaimFilter.of(null, null, null, null, "adj-002", null).assignedAdjuster())
                .isEqualTo("adj-002");

        ClaimFilter none = ClaimFilter.of(null, null, null, null, null, null);
        assertThat(none.assignedAdjuster()).isNull();
        assertThat(none.unassignedOnly()).isFalse();
        assertThat(none.statuses()).isEqualTo(List.of());
    }
}
