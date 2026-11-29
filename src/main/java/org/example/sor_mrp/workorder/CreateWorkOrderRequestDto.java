package org.example.sor_mrp.workorder;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record CreateWorkOrderRequestDto(
        @NotNull Long targetItemId,
        @NotNull @Positive Integer quantity,
        Long assignedTo,
        WorkOrder.Status status,
        LocalDate dueBy,
        OffsetDateTime completedAt,
        String notes) {}
