package org.example.sor_mrp.workorder.fulfillment_issue;

import java.time.Instant;

public record FulfillmentIssueResponseDto(
        Long id,
        Long workOrderId,
        Long itemId,
        String itemNumber,
        Integer shortageQuantity,
        String notes,
        Instant createdAt,
        Instant resolvedAt) {

    public boolean isResolved() {
        return resolvedAt != null;
    }
}
