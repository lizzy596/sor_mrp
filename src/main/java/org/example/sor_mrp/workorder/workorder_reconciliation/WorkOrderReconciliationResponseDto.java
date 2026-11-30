package org.example.sor_mrp.workorder.workorder_reconciliation;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record WorkOrderReconciliationResponseDto(
        Long id,
        String workOrderNumber,
        Long targetItemId,
        String targetItemNumber,
        Long componentItemId,
        String componentItemNumber,
        BigDecimal expectedQuantity,
        BigDecimal actualQuantityUsed,
        String notes,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt) {

  public static WorkOrderReconciliationResponseDto from(
          WorkOrderReconciliation entity, String targetItemNumber, String componentItemNumber) {
    if (entity == null) {
      return null;
    }
    return new WorkOrderReconciliationResponseDto(
            entity.getId(),
            entity.getWorkOrderNumber(),
            entity.getTargetItemId(),
            targetItemNumber,
            entity.getComponentItemId(),
            componentItemNumber,
            entity.getExpectedQuantity(),
            entity.getActualQuantityUsed(),
            entity.getNotes(),
            entity.getCreatedAt(),
            entity.getUpdatedAt());
  }

  public static WorkOrderReconciliationResponseDto from(WorkOrderReconciliation entity) {
    return from(entity, null, null);
  }
}
