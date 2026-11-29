package org.example.sor_mrp.workorder;

import java.time.OffsetDateTime;

public record WorkOrderResponseDto(
        Long id,
        String workOrderNumber,
        WorkOrder.Status status,
        Long targetItemId,
        String targetItemNumber,
        Integer quantity,
        Long assignedTo,
        String assignedToEmail,
        Long createdBy,
        String createdByEmail,
        OffsetDateTime dueBy,
        OffsetDateTime completedAt,
        String notes,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static WorkOrderResponseDto from(
            WorkOrder entity,
            String targetItemNumber,
            String assignedToEmail,
            String createdByEmail) {
        if (entity == null) {
            return null;
        }
        return new WorkOrderResponseDto(
                entity.getId(),
                entity.getWorkOrderNumber(),
                entity.getStatus(),
                entity.getTargetItemId(),
                targetItemNumber,
                entity.getQuantity(),
                entity.getAssignedTo(),
                assignedToEmail,
                entity.getCreatedBy(),
                createdByEmail,
                entity.getDueBy(),
                entity.getCompletedAt(),
                entity.getNotes(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    public static WorkOrderResponseDto from(
            WorkOrder entity,
            String targetItemNumber,
            String assignedToEmail) {
        return from(entity, targetItemNumber, assignedToEmail, null);
    }

    public static WorkOrderResponseDto from(WorkOrder entity, String targetItemNumber) {
        return from(entity, targetItemNumber, null, null);
    }

    public static WorkOrderResponseDto from(WorkOrder entity) {
        return from(entity, null, null, null);
    }

    public static WorkOrderResponseDto fromWorkOrder(WorkOrder entity) {
        return from(entity, null, null, null);
    }
}
