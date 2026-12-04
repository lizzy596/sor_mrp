package org.example.sor_mrp.workorder.fulfillment_issue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.example.sor_mrp.shared.configuration.utils.JdbcPaginationHelper;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/fulfillment-issues")
public class FulfillmentIssueController {

    private final FulfillmentIssueService fulfillmentIssueService;

    public FulfillmentIssueController(FulfillmentIssueService fulfillmentIssueService) {
        this.fulfillmentIssueService = fulfillmentIssueService;
    }

    @GetMapping
    public ResponseEntity<JdbcPaginationHelper.PaginatedResult<FulfillmentIssueResponseDto>> getAll(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long workOrderId,
            @RequestParam(required = false) Long itemId,
            @RequestParam(required = false) String itemNumber,
            @RequestParam(required = false) Boolean resolved,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "created_at") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {

        Map<String, String> filters = new HashMap<>();
        if (workOrderId != null) {
            filters.put("work_order_id", workOrderId.toString());
        }
        if (itemId != null) {
            filters.put("item_id", itemId.toString());
        }
        if (itemNumber != null && !itemNumber.isBlank()) {
            filters.put("item_number", itemNumber.trim());
        }
        if (resolved != null) {
            filters.put("resolved", resolved.toString());
        }

        return ResponseEntity.ok(
                fulfillmentIssueService.getAll(filters, search, page, size, sortBy, sortDir));
    }

    @GetMapping("/work-order/{workOrderId}")
    public ResponseEntity<List<FulfillmentIssueResponseDto>> getByWorkOrderId(
            @PathVariable Long workOrderId) {
        return ResponseEntity.ok(fulfillmentIssueService.getByWorkOrderId(workOrderId));
    }
}
