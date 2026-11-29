package org.example.sor_mrp.workorder;

import java.util.List;
import org.example.sor_mrp.workorder.workorder_reconciliation.WorkOrderReconciliationResponseDto;

public record WorkOrderWithReconciliationsResponseDto(
        WorkOrderResponseDto workOrder,
        List<WorkOrderReconciliationResponseDto> reconciliations
) {}
