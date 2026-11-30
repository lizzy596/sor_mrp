package org.example.sor_mrp.workorder.workorder_reconciliation;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record UpdateWorkOrderReconciliationRequestDto(
        @NotNull Long reconciliationId,
        @NotNull Long componentItemId,
        @NotNull @DecimalMin(value = "0.0", inclusive = true) BigDecimal actualQuantityUsed,
        String notes
) {}
