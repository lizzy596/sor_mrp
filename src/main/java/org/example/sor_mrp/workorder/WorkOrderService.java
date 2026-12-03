package org.example.sor_mrp.workorder;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.example.sor_mrp.bom.bom_item.BomItem;
import org.example.sor_mrp.bom.bom_item.BomItemRepository;
import org.example.sor_mrp.item.Item;
import org.example.sor_mrp.item.ItemRepository;
import org.example.sor_mrp.shared.configuration.utils.JdbcPaginationHelper;
import org.example.sor_mrp.user.User;
import org.example.sor_mrp.user.UserRepository;
import org.example.sor_mrp.workorder.fulfillment_issue.FulfillmentIssue;
import org.example.sor_mrp.workorder.fulfillment_issue.FulfillmentIssueRepository;
import org.example.sor_mrp.workorder.workorder_reconciliation.UpdateWorkOrderReconciliationRequestDto;
import org.example.sor_mrp.workorder.workorder_reconciliation.WorkOrderReconciliation;
import org.example.sor_mrp.workorder.workorder_reconciliation.WorkOrderReconciliationRepository;
import org.example.sor_mrp.workorder.workorder_reconciliation.WorkOrderReconciliationResponseDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class WorkOrderService {

  private static final DateTimeFormatter WO_DATE_FORMAT = DateTimeFormatter.BASIC_ISO_DATE;

  private final WorkOrderRepository workOrderRepository;
  private final WorkOrderReconciliationRepository workOrderReconciliationRepository;
  private final ItemRepository itemRepository;
  private final BomItemRepository bomItemRepository;
  private final UserRepository userRepository;
  private final FulfillmentIssueRepository fulfillmentIssueRepository;

  public WorkOrderService(
          WorkOrderRepository workOrderRepository,
          ItemRepository itemRepository,
          BomItemRepository bomItemRepository,
          FulfillmentIssueRepository fulfillmentIssueRepository,
          UserRepository userRepository,
          WorkOrderReconciliationRepository workOrderReconciliationRepository) {
    this.workOrderRepository = workOrderRepository;
    this.itemRepository = itemRepository;
    this.bomItemRepository = bomItemRepository;
    this.userRepository = userRepository;
    this.workOrderReconciliationRepository = workOrderReconciliationRepository;
    this.fulfillmentIssueRepository = fulfillmentIssueRepository;
  }

  public JdbcPaginationHelper.PaginatedResult<WorkOrder> queryWorkOrders(
          Map<String, String> filters,
          String search,
          int page,
          int size,
          String sortBy,
          String sortDir) {
    int pageIndex = Math.max(0, page - 1);
    return workOrderRepository.findAllFiltered(filters, search, pageIndex, size, sortBy, sortDir);
  }

  public List<WorkOrderResponseDto> findAll() {
    return toResponseDtos(workOrderRepository.findAll());
  }

  public WorkOrderResponseDto findById(Long id) {
    return toResponseDto(getWorkOrderOrThrow(id));
  }

  public WorkOrderWithReconciliationsResponseDto findByIdWithReconciliations(Long id) {
    WorkOrder workOrder = getWorkOrderOrThrow(id);
    return buildWithReconciliations(workOrder);
  }

  public List<WorkOrderResponseDto> toResponseDtos(List<WorkOrder> workOrders) {
    if (workOrders == null || workOrders.isEmpty()) {
      return List.of();
    }

    Set<Long> targetItemIds =
            workOrders.stream()
                    .map(WorkOrder::getTargetItemId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());

    Set<Long> userIds =
            workOrders.stream()
                    .flatMap(wo -> Stream.of(wo.getAssignedTo(), wo.getCreatedBy()))
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());

    Map<Long, String> itemNumberById =
            targetItemIds.isEmpty()
                    ? Map.of()
                    : itemRepository.findAllById(targetItemIds).stream()
                    .collect(Collectors.toMap(Item::getId, Item::getItemNumber));

    Map<Long, String> userEmailById =
            userIds.isEmpty()
                    ? Map.of()
                    : userRepository.findAllById(userIds).stream()
                    .collect(Collectors.toMap(User::getId, User::getEmail));

    return workOrders.stream()
            .map(
                    wo ->
                            WorkOrderResponseDto.from(
                                    wo,
                                    itemNumberById.get(wo.getTargetItemId()),
                                    wo.getAssignedTo() != null ? userEmailById.get(wo.getAssignedTo()) : null,
                                    wo.getCreatedBy() != null ? userEmailById.get(wo.getCreatedBy()) : null))
            .toList();
  }

  @Transactional
  public WorkOrderResponseDto create(CreateWorkOrderRequestDto request, Long createdBy) {
    Objects.requireNonNull(request, "CreateWorkOrderRequestDto must not be null");
    Objects.requireNonNull(request.targetItemId(), "Target item ID must not be null");
    if (request.quantity() <= 0) {
      throw new IllegalArgumentException("Work order quantity must be greater than 0");
    }

    String generatedWorkOrderNumber = generateWorkOrderNumber();
    Item targetItem =
            itemRepository
                    .findById(request.targetItemId())
                    .orElseThrow(
                            () -> new NoSuchElementException("Item not found: " + request.targetItemId()));

    WorkOrder entity =
            new WorkOrder(
                    generatedWorkOrderNumber,
                    request.status() != null ? request.status() : WorkOrder.Status.PLANNED,
                    request.targetItemId(),
                    request.quantity(),
                    request.assignedTo(),
                    createdBy,
                    request.dueBy());

    if (request.notes() != null) {
      String trimmed = request.notes().trim();
      entity.setNotes(trimmed.isEmpty() ? null : trimmed);
    }

    WorkOrder saved = workOrderRepository.save(entity);

    List<BomItem> bomItems = bomItemRepository.findByParentItemNumber(targetItem.getItemNumber());
    BigDecimal orderQty = BigDecimal.valueOf(saved.getQuantity());
    Instant now = Instant.now();

    // Batch-load all component items to avoid N+1 queries
    Set<String> childItemNumbers =
            bomItems.stream()
                    .map(BomItem::getChildItemNumber)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());

    Map<String, Item> componentItemsByNumber = new HashMap<>();
    if (!childItemNumbers.isEmpty()) {
      for (Item item : itemRepository.findByItemNumberIn(childItemNumbers)) {
        componentItemsByNumber.put(item.getItemNumber(), item);
      }
      for (String childItemNumber : childItemNumbers) {
        if (!componentItemsByNumber.containsKey(childItemNumber)) {
          throw new NoSuchElementException("Component item not found: " + childItemNumber);
        }
      }
    }

    List<WorkOrderReconciliation> reconciliations = new ArrayList<>(bomItems.size());
    List<FulfillmentIssue> fulfillmentIssues = new ArrayList<>();
    List<Item> itemsToSave = new ArrayList<>(bomItems.size());

    for (BomItem bomItem : bomItems) {
      Item componentItem = componentItemsByNumber.get(bomItem.getChildItemNumber());
      if (componentItem == null) {
        throw new NoSuchElementException(
                "Component item not found: " + bomItem.getChildItemNumber());
      }

      BigDecimal bomQty = bomItem.getQuantity() != null ? bomItem.getQuantity() : BigDecimal.ZERO;
      BigDecimal expectedQty = bomQty.multiply(orderQty);
      if (expectedQty.signum() < 0) {
        throw new IllegalArgumentException(
                "Expected BOM quantity cannot be negative for item: " + componentItem.getItemNumber());
      }

      reconciliations.add(
              new WorkOrderReconciliation(
                      saved.getWorkOrderNumber(),
                      saved.getTargetItemId(),
                      componentItem.getId(),
                      expectedQty));

      int requiredUnits = expectedQty.setScale(0, RoundingMode.CEILING).intValueExact();
      int availableUnits = componentItem.getQuantity() != null ? componentItem.getQuantity() : 0;

      if (availableUnits < requiredUnits) {
        int shortageUnits = requiredUnits - availableUnits;
        Integer shortageQuantity = shortageUnits;
        componentItem.setQuantity(0);
        itemsToSave.add(componentItem);

        String notes =
                String.format(
                        "Insufficient inventory for item %s (ID %d) on work order %s: needed %s "
                                + "(required units: %d), available %d, short by %d.",
                        componentItem.getItemNumber(),
                        componentItem.getId(),
                        saved.getWorkOrderNumber(),
                        expectedQty.toPlainString(),
                        requiredUnits,
                        availableUnits,
                        shortageUnits);

        fulfillmentIssues.add(
                new FulfillmentIssue(
                        null,
                        saved.getId(),
                        componentItem.getId(),
                        shortageQuantity,
                        notes,
                        now,
                        null));
      } else {
        componentItem.setQuantity(availableUnits - requiredUnits);
        itemsToSave.add(componentItem);
      }
    }

    if (!itemsToSave.isEmpty()) {
      itemRepository.saveAll(itemsToSave);
    }
    if (!reconciliations.isEmpty()) {
      workOrderReconciliationRepository.saveAll(reconciliations);
    }
    if (!fulfillmentIssues.isEmpty()) {
      fulfillmentIssueRepository.saveAll(fulfillmentIssues);
      saved.addIssues(fulfillmentIssues.size());
      saved = workOrderRepository.save(saved);
    }

    String assignedToEmail = resolveUserEmail(saved.getAssignedTo());
    String createdByEmail = resolveUserEmail(saved.getCreatedBy());
    return WorkOrderResponseDto.from(
            saved, targetItem.getItemNumber(), assignedToEmail, createdByEmail);
  }

  @Transactional
  public WorkOrderWithReconciliationsResponseDto update(
          Long id, UpdateWorkOrderWithReconciliationsRequestDto request) {
    WorkOrder workOrder = getWorkOrderOrThrow(id);
    boolean workOrderChanged = false;
    boolean quantityChanged = false;

    if (request.assignedTo() != null
            && !Objects.equals(workOrder.getAssignedTo(), request.assignedTo())) {
      workOrder.setAssignedTo(request.assignedTo());
      workOrderChanged = true;
    }
    if (request.status() != null && workOrder.getStatus() != request.status()) {
      workOrder.setStatus(request.status());
      workOrderChanged = true;
    }
    if (request.quantity() != null) {
      if (request.quantity() <= 0) {
        throw new IllegalArgumentException("Quantity must be greater than 0");
      }
      if (!request.quantity().equals(workOrder.getQuantity())) {
        workOrder.setQuantity(request.quantity());
        quantityChanged = true;
        workOrderChanged = true;
      }
    }
    if (request.dueBy() != null && !Objects.equals(workOrder.getDueBy(), request.dueBy())) {
      workOrder.setDueBy(request.dueBy());
      workOrderChanged = true;
    }
    if (request.notes() != null) {
      String normalizedNotes = normalizeNotes(request.notes());
      String currentNotes = normalizeNotes(workOrder.getNotes());
      if (!Objects.equals(currentNotes, normalizedNotes)) {
        workOrder.setNotes(normalizedNotes);
        workOrderChanged = true;
      }
    }

    if (workOrderChanged) {
      workOrderRepository.save(workOrder);
    }

    if (quantityChanged) {
      recalculateExpectedQuantities(workOrder);
    }

    if (request.reconciliations() != null && !request.reconciliations().isEmpty()) {
      applyReconciliationUpdates(workOrder, request.reconciliations());
    }

    return buildWithReconciliations(workOrder);
  }

  @Transactional
  public WorkOrderResponseDto updateStatus(Long id, WorkOrder.Status status) {
    if (status == null) {
      throw new IllegalArgumentException("Status must not be null");
    }
    WorkOrder workOrder = getWorkOrderOrThrow(id);
    workOrder.setStatus(status);
    workOrderRepository.save(workOrder);
    return toResponseDto(workOrder);
  }

  @Transactional
  public void delete(Long id) {
    if (!workOrderRepository.existsById(id)) {
      throw new NoSuchElementException("WorkOrder not found: " + id);
    }
    workOrderRepository.deleteById(id);
  }

  private void recalculateExpectedQuantities(WorkOrder workOrder) {
    Item targetItem =
            itemRepository
                    .findById(workOrder.getTargetItemId())
                    .orElseThrow(
                            () -> new NoSuchElementException("Item not found: " + workOrder.getTargetItemId()));

    Map<Long, BigDecimal> bomQtyByComponentId = new HashMap<>();
    for (BomItem bomItem : bomItemRepository.findByParentItemNumber(targetItem.getItemNumber())) {
      itemRepository
              .findByItemNumber(bomItem.getChildItemNumber())
              .ifPresent(
                      component -> bomQtyByComponentId.put(component.getId(), bomItem.getQuantity()));
    }

    BigDecimal orderQty = BigDecimal.valueOf(workOrder.getQuantity());
    List<WorkOrderReconciliation> reconciliations =
            workOrderReconciliationRepository.findByWorkOrderNumberOrderByIdAsc(
                    workOrder.getWorkOrderNumber());

    List<WorkOrderReconciliation> changedRows = new ArrayList<>();
    for (WorkOrderReconciliation rec : reconciliations) {
      BigDecimal perUnitQty = bomQtyByComponentId.get(rec.getComponentItemId());
      if (perUnitQty != null) {
        BigDecimal newExpected = perUnitQty.multiply(orderQty);
        if (!isSameBigDecimal(rec.getExpectedQuantity(), newExpected)) {
          rec.setExpectedQuantity(newExpected);
          changedRows.add(rec);
        }
      }
    }

    if (!changedRows.isEmpty()) {
      workOrderReconciliationRepository.saveAll(changedRows);
    }
  }

  private void applyReconciliationUpdates(
          WorkOrder workOrder, List<UpdateWorkOrderReconciliationRequestDto> updates) {
    if (updates == null || updates.isEmpty()) {
      return;
    }

    List<WorkOrderReconciliation> existing =
            workOrderReconciliationRepository.findByWorkOrderNumberOrderByIdAsc(
                    workOrder.getWorkOrderNumber());

    Map<Long, WorkOrderReconciliation> byId =
            existing.stream()
                    .collect(Collectors.toMap(WorkOrderReconciliation::getId, Function.identity()));

    Map<Long, WorkOrderReconciliation> byComponentItemId =
            existing.stream()
                    .collect(
                            Collectors.toMap(WorkOrderReconciliation::getComponentItemId, Function.identity()));

    List<WorkOrderReconciliation> changedRows = new ArrayList<>();

    for (UpdateWorkOrderReconciliationRequestDto req : updates) {
      if (req == null) {
        continue;
      }

      WorkOrderReconciliation target =
              resolveTargetReconciliation(workOrder, req, byId, byComponentItemId);

      boolean rowChanged = false;

      if (req.actualQuantityUsed() != null) {
        if (req.actualQuantityUsed().compareTo(BigDecimal.ZERO) < 0) {
          throw new IllegalArgumentException("actualQuantityUsed must not be negative");
        }
        if (!isSameBigDecimal(target.getActualQuantityUsed(), req.actualQuantityUsed())) {
          // Compute delta against target.getActualQuantityUsed() here when hooking up inventory
          // adjustments.
          target.setActualQuantityUsed(req.actualQuantityUsed());
          rowChanged = true;
        }
      }

      if (req.notes() != null) {
        String normalizedNotes = normalizeNotes(req.notes());
        String currentNotes = normalizeNotes(target.getNotes());
        if (!Objects.equals(currentNotes, normalizedNotes)) {
          target.setNotes(normalizedNotes);
          rowChanged = true;
        }
      }

      if (rowChanged) {
        changedRows.add(target);
      }
    }

    if (!changedRows.isEmpty()) {
      workOrderReconciliationRepository.saveAll(changedRows);
    }
  }

  private WorkOrderReconciliation resolveTargetReconciliation(
          WorkOrder workOrder,
          UpdateWorkOrderReconciliationRequestDto req,
          Map<Long, WorkOrderReconciliation> byId,
          Map<Long, WorkOrderReconciliation> byComponentItemId) {
    if (req.reconciliationId() != null) {
      WorkOrderReconciliation target = byId.get(req.reconciliationId());
      if (target == null) {
        throw new NoSuchElementException(
                "Reconciliation "
                        + req.reconciliationId()
                        + " not found for work order "
                        + workOrder.getWorkOrderNumber());
      }
      if (req.componentItemId() != null
              && !req.componentItemId().equals(target.getComponentItemId())) {
        throw new IllegalArgumentException(
                "Reconciliation "
                        + req.reconciliationId()
                        + " does not match componentItemId "
                        + req.componentItemId());
      }
      return target;
    }

    if (req.componentItemId() != null) {
      WorkOrderReconciliation target = byComponentItemId.get(req.componentItemId());
      if (target == null) {
        throw new NoSuchElementException(
                "Reconciliation for component item "
                        + req.componentItemId()
                        + " not found for work order "
                        + workOrder.getWorkOrderNumber());
      }
      return target;
    }

    throw new IllegalArgumentException(
            "Each reconciliation update must specify reconciliationId or componentItemId");
  }

  private boolean isSameBigDecimal(BigDecimal current, BigDecimal incoming) {
    if (current == null && incoming == null) {
      return true;
    }
    if (current == null || incoming == null) {
      return false;
    }
    return current.compareTo(incoming) == 0;
  }

  private String normalizeNotes(String notes) {
    if (notes == null) {
      return null;
    }
    String trimmed = notes.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  private WorkOrderWithReconciliationsResponseDto buildWithReconciliations(WorkOrder workOrder) {
    WorkOrderResponseDto workOrderDto = toResponseDto(workOrder);
    List<WorkOrderReconciliation> rows =
            workOrderReconciliationRepository.findByWorkOrderNumberOrderByIdAsc(
                    workOrder.getWorkOrderNumber());

    Set<Long> itemIds = new HashSet<>();
    if (workOrder.getTargetItemId() != null) {
      itemIds.add(workOrder.getTargetItemId());
    }
    for (WorkOrderReconciliation row : rows) {
      if (row.getTargetItemId() != null) {
        itemIds.add(row.getTargetItemId());
      }
      if (row.getComponentItemId() != null) {
        itemIds.add(row.getComponentItemId());
      }
    }

    Map<Long, String> itemNumberById =
            itemIds.isEmpty()
                    ? Map.of()
                    : itemRepository.findAllById(itemIds).stream()
                    .collect(Collectors.toMap(Item::getId, Item::getItemNumber));

    List<WorkOrderReconciliationResponseDto> reconciliations =
            rows.stream()
                    .map(
                            row ->
                                    WorkOrderReconciliationResponseDto.from(
                                            row,
                                            itemNumberById.get(row.getTargetItemId()),
                                            itemNumberById.get(row.getComponentItemId())))
                    .toList();

    return new WorkOrderWithReconciliationsResponseDto(workOrderDto, reconciliations);
  }

  private String generateWorkOrderNumber() {
    String datePart = LocalDate.now().format(WO_DATE_FORMAT);
    String suffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    return "WO-" + datePart + "-" + suffix;
  }

  private WorkOrder getWorkOrderOrThrow(Long id) {
    return workOrderRepository
            .findById(id)
            .orElseThrow(() -> new NoSuchElementException("WorkOrder not found: " + id));
  }

  private WorkOrderResponseDto toResponseDto(WorkOrder workOrder) {
    String itemNumber = resolveItemNumber(workOrder.getTargetItemId());
    String assignedToEmail = resolveUserEmail(workOrder.getAssignedTo());
    String createdByEmail = resolveUserEmail(workOrder.getCreatedBy());
    return WorkOrderResponseDto.from(workOrder, itemNumber, assignedToEmail, createdByEmail);
  }

  private String resolveItemNumber(Long targetItemId) {
    if (targetItemId == null) {
      return null;
    }
    return itemRepository.findById(targetItemId).map(Item::getItemNumber).orElse(null);
  }

  private String resolveUserEmail(Long userId) {
    if (userId == null) {
      return null;
    }
    return userRepository.findById(userId).map(User::getEmail).orElse(null);
  }
}
