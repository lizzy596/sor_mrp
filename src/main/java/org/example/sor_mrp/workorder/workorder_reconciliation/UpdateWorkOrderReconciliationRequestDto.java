package org.example.sor_mrp.workorder.workorder_reconciliation;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record UpdateWorkOrderReconciliationRequestDto(
    @NotNull Long reconciliationId,
    Long componentItemId,
    @NotNull @DecimalMin(value = "0.0000", inclusive = true) @Digits(integer = 12, fraction = 4)
        BigDecimal actualQuantityUsed,
    @Size(max = 1000) String notes) {
  public UpdateWorkOrderReconciliationRequestDto {
    if (notes != null) {
      String trimmed = notes.trim();
      notes = trimmed.isEmpty() ? null : trimmed;
    }
  }
}
