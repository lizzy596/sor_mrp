package org.example.sor_mrp.workorder;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.example.sor_mrp.shared.configuration.utils.JdbcPaginationHelper;
import org.example.sor_mrp.workorder.workorder_reconciliation.UpdateWorkOrderReconciliationRequestDto;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/work-orders")
public class WorkOrderController {

  private final WorkOrderService workOrderService;

  public WorkOrderController(WorkOrderService workOrderService) {
    this.workOrderService = workOrderService;
  }

  public record UpdateStatusRequest(@NotNull WorkOrder.Status status) {}

  @GetMapping
  public ResponseEntity<?> getWorkOrders(
          @RequestParam Map<String, String> allParams,
          @RequestParam(defaultValue = "1") int page,
          @RequestParam(defaultValue = "10") int limit,
          @RequestParam(defaultValue = "created_at") String sortBy,
          @RequestParam(defaultValue = "DESC") String sortDir,
          @RequestParam(required = false) String search) {
    Map<String, String> filters = new HashMap<>(allParams);
    filters.remove("page");
    filters.remove("limit");
    filters.remove("sortBy");
    filters.remove("sortDir");
    filters.remove("search");

    JdbcPaginationHelper.PaginatedResult<WorkOrder> result =
            workOrderService.queryWorkOrders(filters, search, page, limit, sortBy, sortDir);

    List<WorkOrderResponseDto> workOrderResponses =
            workOrderService.toResponseDtos(result.results());

    return ResponseEntity.ok(
            Map.of(
                    "results", workOrderResponses,
                    "page", result.page(),
                    "limit", result.limit(),
                    "totalPages", result.totalPages(),
                    "totalResults", result.totalResults()));
  }

  @GetMapping("/{id}")
  public ResponseEntity<WorkOrderResponseDto> getById(@PathVariable Long id) {
    return ResponseEntity.ok(workOrderService.findById(id));
  }

  @GetMapping("/{id}/with-reconciliations")
  public ResponseEntity<WorkOrderWithReconciliationsResponseDto> getByIdWithReconciliations(
          @PathVariable Long id) {
    return ResponseEntity.ok(workOrderService.findByIdWithReconciliations(id));
  }

  @PostMapping
  public ResponseEntity<WorkOrderResponseDto> create(
          @Valid @RequestBody CreateWorkOrderRequestDto request) {
    Long createdBy = resolveCurrentUserId();
    WorkOrderResponseDto created = workOrderService.create(request, createdBy);
    return ResponseEntity.created(URI.create("/api/work-orders/" + created.id())).body(created);
  }

  @PatchMapping("/{id}")
  public ResponseEntity<WorkOrderResponseDto> update(
          @PathVariable Long id, @Valid @RequestBody UpdateWorkOrderRequestDto request) {
    return ResponseEntity.ok(workOrderService.update(id, request));
  }

  @PatchMapping("/{id}/reconciliations")
  public ResponseEntity<WorkOrderWithReconciliationsResponseDto> updateReconciliations(
          @PathVariable Long id,
          @RequestBody @NotEmpty List<@Valid UpdateWorkOrderReconciliationRequestDto> updates) {
    return ResponseEntity.ok(workOrderService.updateReconciliations(id, updates));
  }

  @PatchMapping("/{id}/status")
  public ResponseEntity<WorkOrderResponseDto> updateStatus(
          @PathVariable Long id, @Valid @RequestBody UpdateStatusRequest request) {
    return ResponseEntity.ok(workOrderService.updateStatus(id, request.status()));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable Long id) {
    workOrderService.delete(id);
    return ResponseEntity.noContent().build();
  }

  private Long resolveCurrentUserId() {
    // Replace with your authenticated user lookup from SecurityContext / principal
    return 1L;
  }
}
