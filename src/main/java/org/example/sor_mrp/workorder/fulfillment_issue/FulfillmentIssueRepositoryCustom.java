package org.example.sor_mrp.workorder.fulfillment_issue;

import java.util.Map;
import org.example.sor_mrp.shared.configuration.utils.JdbcPaginationHelper;

public interface FulfillmentIssueRepositoryCustom {
    JdbcPaginationHelper.PaginatedResult<FulfillmentIssueResponseDto> findAllFiltered(
            Map<String, String> filters,
            String search,
            int page,
            int size,
            String sortBy,
            String sortDir);
}