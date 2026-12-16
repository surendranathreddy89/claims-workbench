package com.protectyou.claims.reserve;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Calculates exposure for many claims in ONE query (used for a whole list page).
 * <p>
 * Reserve rows are snapshots: ROW_NUMBER() picks the latest row per (claim, category),
 * ordered by created_at then id. Only that row is used; rows are never added together.
 * Payments are summed per category (payment.category, added in V3).
 */
@Repository
public class ClaimExposureQuery {

    private static final String SQL = """
            WITH latest_reserve AS (
                SELECT r.claim_id,
                       r.category,
                       r.amount,
                       ROW_NUMBER() OVER (PARTITION BY r.claim_id, r.category
                                          ORDER BY r.created_at DESC, r.id DESC) AS rn
                FROM reserve r
                WHERE r.claim_id IN (:claimIds)
            ),
            outstanding AS (
                -- rn = 1 leaves at most one row per category, so MAX just picks that row's amount
                SELECT claim_id,
                       MAX(CASE WHEN category = 'INDEMNITY' THEN amount END) AS indemnity_outstanding,
                       MAX(CASE WHEN category = 'EXPENSE'   THEN amount END) AS expense_outstanding
                FROM latest_reserve
                WHERE rn = 1
                GROUP BY claim_id
            ),
            paid AS (
                -- payments are real money out, so these ARE summed
                SELECT p.claim_id,
                       SUM(CASE WHEN p.category = 'INDEMNITY' THEN p.amount ELSE 0 END) AS indemnity_paid,
                       SUM(CASE WHEN p.category = 'EXPENSE'   THEN p.amount ELSE 0 END) AS expense_paid
                FROM payment p
                WHERE p.claim_id IN (:claimIds)
                GROUP BY p.claim_id
            )
            SELECT c.id                                    AS claim_id,
                   COALESCE(o.indemnity_outstanding, 0)    AS indemnity_outstanding,
                   COALESCE(o.expense_outstanding, 0)      AS expense_outstanding,
                   COALESCE(pd.indemnity_paid, 0)          AS indemnity_paid,
                   COALESCE(pd.expense_paid, 0)            AS expense_paid
            FROM claim c
            LEFT JOIN outstanding o ON o.claim_id = c.id
            LEFT JOIN paid pd       ON pd.claim_id = c.id
            WHERE c.id IN (:claimIds)
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public ClaimExposureQuery(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Claims without reserves or payments are returned with zero amounts. */
    public Map<Long, ClaimExposure> findByClaimIds(Collection<Long> claimIds) {
        Map<Long, ClaimExposure> result = new HashMap<>();
        if (claimIds.isEmpty()) {
            return result;
        }
        MapSqlParameterSource params = new MapSqlParameterSource("claimIds", claimIds);
        jdbc.query(SQL, params, rs -> {
            result.put(rs.getLong("claim_id"), new ClaimExposure(
                    money(rs.getBigDecimal("indemnity_outstanding")),
                    money(rs.getBigDecimal("expense_outstanding")),
                    money(rs.getBigDecimal("indemnity_paid")),
                    money(rs.getBigDecimal("expense_paid"))));
        });
        return result;
    }

    public ClaimExposure findByClaimId(Long claimId) {
        return findByClaimIds(List.of(claimId)).getOrDefault(claimId, ClaimExposure.NONE);
    }

    /** DB values are DECIMAL(19,2); normalise COALESCE(…, 0) results to scale 2 as well. */
    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.UNNECESSARY);
    }
}
