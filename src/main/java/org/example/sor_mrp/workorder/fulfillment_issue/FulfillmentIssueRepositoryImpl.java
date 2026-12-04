package org.example.sor_mrp.workorder.fulfillment_issue;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.example.sor_mrp.shared.configuration.utils.JdbcPaginationHelper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class FulfillmentIssueRepositoryImpl implements FulfillmentIssueRepositoryCustom {

    private static final String TABLE_SOURCE =
            "(SELECT fi.id, fi.work_order_id, fi.item_id, i.item_number, fi.shortage_qty, "
                    + "fi.notes, fi.created_at, fi.resolved_at "
                    + "FROM fulfillment_issue fi "
                    + "LEFT JOIN items i ON i.id = fi.item_id) fulfillment_issues";

    private static final List<String> ALLOWED_COLUMNS =
            List.of(
                    "id",
                    "work_order_id",
                    "item_id",
                    "item_number",
                    "shortage_qty",
                    "created_at",
                    "resolved_at");

    private static final List<String> SEARCHABLE_COLUMNS = List.of("item_number", "notes");

    private final NamedParameterJdbcTemplate jdbcTemplate;
    private final JdbcPaginationHelper paginationHelper;

    public FulfillmentIssueRepositoryImpl(
            NamedParameterJdbcTemplate jdbcTemplate, JdbcPaginationHelper paginationHelper) {
        this.jdbcTemplate = jdbcTemplate;
        this.paginationHelper = paginationHelper;
    }

    @Override
    public JdbcPaginationHelper.PaginatedResult<FulfillmentIssueResponseDto> findAllFiltered(
            Map<String, String> filters,
            String search,
            int page,
            int size,
            String sortBy,
            String sortDir) {

        return JdbcPaginationHelper.paginate(
                jdbcTemplate,
                TABLE_SOURCE,
                filters,
                search,
                SEARCHABLE_COLUMNS,
                ALLOWED_COLUMNS,
                page,
                size,
                sortBy,
                sortDir,
                (rs, rowNum) -> {
                    Timestamp createdTs = rs.getTimestamp("created_at");
                    Timestamp resolvedTs = rs.getTimestamp("resolved_at");
                    Instant createdAt = createdTs != null ? createdTs.toInstant() : null;
                    Instant resolvedAt = resolvedTs != null ? resolvedTs.toInstant() : null;

                    return new FulfillmentIssueResponseDto(
                            rs.getLong("id"),
                            rs.getLong("work_order_id"),
                            rs.getLong("item_id"),
                            rs.getString("item_number"),
                            rs.getInt("shortage_qty"),
                            rs.getString("notes"),
                            createdAt,
                            resolvedAt);
                });
    }
}
