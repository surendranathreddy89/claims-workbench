package com.protectyou.claims.claim;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.protectyou.claims.common.Market;
import com.protectyou.claims.common.ProductType;

/**
 * Read-side query for the claims list (plain SQL via JDBC, no entities).
 * The WHERE clause is built only from fixed fragments; all values are bind parameters.
 * Sort: priority URGENT > HIGH > MEDIUM > LOW, then oldest reported date, then id.
 */
@Repository
class ClaimListQuery {

    /** One row of the list, before exposure is added. */
    record Row(Long id, String claimNumber, String claimantName, ProductType type, Market market,
               ClaimStatus status, ClaimPriority priority, LocalDate reportedDate, LocalDate closedDate) {
    }

    private static final String SELECT = """
            SELECT c.id,
                   c.claim_number,
                   p.name AS claimant_name,
                   c.type,
                   c.market,
                   c.status,
                   c.priority,
                   c.reported_date,
                   CASE WHEN c.status = 'CLOSED' THEN (
                       SELECT DATE(MAX(e.created_at))
                       FROM claim_event e
                       WHERE e.claim_id = c.id
                         AND e.event_type = 'STATUS_CHANGED'
                         AND e.to_status = 'CLOSED'
                   ) END AS closed_date
            FROM claim c
            JOIN party p ON p.id = c.claimant_id
            """;

    private static final String ORDER_BY = """
             ORDER BY CASE c.priority
                          WHEN 'URGENT' THEN 0
                          WHEN 'HIGH'   THEN 1
                          WHEN 'MEDIUM' THEN 2
                          ELSE 3
                      END,
                      c.reported_date ASC,
                      c.id ASC
             LIMIT :limit OFFSET :offset
            """;

    private final NamedParameterJdbcTemplate jdbc;

    ClaimListQuery(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    long count(ClaimFilter filter) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        String sql = "SELECT COUNT(*) FROM claim c" + where(filter, params);
        Long count = jdbc.queryForObject(sql, params, Long.class);
        return count == null ? 0 : count;
    }

    List<Row> findPage(ClaimFilter filter, int limit, long offset) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("limit", limit)
                .addValue("offset", offset);
        String sql = SELECT + where(filter, params) + ORDER_BY;
        return jdbc.query(sql, params, (rs, rowNum) -> new Row(
                rs.getLong("id"),
                rs.getString("claim_number"),
                rs.getString("claimant_name"),
                ProductType.valueOf(rs.getString("type")),
                Market.valueOf(rs.getString("market")),
                ClaimStatus.valueOf(rs.getString("status")),
                ClaimPriority.valueOf(rs.getString("priority")),
                rs.getObject("reported_date", LocalDate.class),
                rs.getObject("closed_date", LocalDate.class)));
    }

    private static String where(ClaimFilter filter, MapSqlParameterSource params) {
        StringBuilder sql = new StringBuilder(" WHERE 1 = 1");
        if (!filter.statuses().isEmpty()) {
            sql.append(" AND c.status IN (:statuses)");
            params.addValue("statuses", names(filter.statuses()));
        }
        if (!filter.priorities().isEmpty()) {
            sql.append(" AND c.priority IN (:priorities)");
            params.addValue("priorities", names(filter.priorities()));
        }
        if (!filter.markets().isEmpty()) {
            sql.append(" AND c.market IN (:markets)");
            params.addValue("markets", names(filter.markets()));
        }
        if (!filter.types().isEmpty()) {
            sql.append(" AND c.type IN (:types)");
            params.addValue("types", names(filter.types()));
        }
        if (filter.unassignedOnly()) {
            sql.append(" AND c.assigned_adjuster IS NULL");
        } else if (filter.assignedAdjuster() != null) {
            sql.append(" AND c.assigned_adjuster = :assignee");
            params.addValue("assignee", filter.assignedAdjuster());
        }
        return sql.toString();
    }

    private static List<String> names(List<? extends Enum<?>> values) {
        return values.stream().map(Enum::name).collect(Collectors.toList());
    }
}
