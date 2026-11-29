package org.example.sor_mrp.workorder.workorder_reconciliation;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record WorkOrderReconciliationResponseDto(
        Long id,
        String workOrderNumber,
        Long targetItemId,
        Long componentItemId,
        BigDecimal expectedQuantity,
        BigDecimal actualQuantityUsed,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static WorkOrderReconciliationResponseDto from(WorkOrderReconciliation entity) {
        if (entity == null) {
            return null;
        }
        return new WorkOrderReconciliationResponseDto(
                entity.getId(),
                entity.getWorkOrderNumber(),
                entity.getTargetItemId(),
                entity.getComponentItemId(),
                entity.getExpectedQuantity(),
                entity.getActualQuantityUsed(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
