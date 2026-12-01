package org.example.sor_mrp.workorder;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import org.example.sor_mrp.workorder.workorder_reconciliation.UpdateWorkOrderReconciliationRequestDto;

public record UpdateWorkOrderWithReconciliationsRequestDto(
    Long assignedTo,
    WorkOrder.Status status,
    @Positive Integer quantity,
    LocalDate dueBy,
    @Size(max = 1000) String notes,
    List<@Valid UpdateWorkOrderReconciliationRequestDto> reconciliations) {
  public UpdateWorkOrderWithReconciliationsRequestDto {
    if (notes != null) {
      String trimmed = notes.trim();
      notes = trimmed.isEmpty() ? null : trimmed;
    }
  }
}
