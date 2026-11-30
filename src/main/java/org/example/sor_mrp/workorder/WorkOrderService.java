package org.example.sor_mrp.workorder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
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
import org.example.sor_mrp.workorder.workorder_reconciliation.*;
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

  public WorkOrderService(
          WorkOrderRepository workOrderRepository,
          ItemRepository itemRepository,
          BomItemRepository bomItemRepository,
          UserRepository userRepository,
          WorkOrderReconciliationRepository workOrderReconciliationRepository) {
    this.workOrderRepository = workOrderRepository;
    this.itemRepository = itemRepository;
    this.bomItemRepository = bomItemRepository;
    this.userRepository = userRepository;
    this.workOrderReconciliationRepository = workOrderReconciliationRepository;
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
                    .filter(id -> id != null)
                    .collect(Collectors.toSet());

    Set<Long> userIds =
            workOrders.stream()
                    .flatMap(wo -> Stream.of(wo.getAssignedTo(), wo.getCreatedBy()))
                    .filter(id -> id != null)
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

    List<WorkOrderReconciliation> rows =
            bomItems.stream()
                    .map(
                            bomItem -> {
                              Item componentItem =
                                      itemRepository
                                              .findByItemNumber(bomItem.getChildItemNumber())
                                              .orElseThrow(
                                                      () ->
                                                              new NoSuchElementException(
                                                                      "Component item not found: "
                                                                              + bomItem.getChildItemNumber()));
                              BigDecimal expectedQty = bomItem.getQuantity().multiply(orderQty);
                              return new WorkOrderReconciliation(
                                      saved.getWorkOrderNumber(),
                                      saved.getTargetItemId(),
                                      componentItem.getId(),
                                      expectedQty);
                            })
                    .toList();

    workOrderReconciliationRepository.saveAll(rows);

    String assignedToEmail = resolveUserEmail(saved.getAssignedTo());
    String createdByEmail = resolveUserEmail(saved.getCreatedBy());
    return WorkOrderResponseDto.from(
            saved, targetItem.getItemNumber(), assignedToEmail, createdByEmail);
  }

  @Transactional
  public WorkOrderResponseDto update(Long id, UpdateWorkOrderRequestDto request) {
    WorkOrder workOrder = getWorkOrderOrThrow(id);
    boolean quantityChanged = false;

    if (request.assignedTo() != null) {
      workOrder.setAssignedTo(request.assignedTo());
    }
    if (request.status() != null) {
      workOrder.setStatus(request.status());
    }
    if (request.quantity() != null) {
      if (request.quantity() <= 0) {
        throw new IllegalArgumentException("Quantity must be greater than 0");
      }
      if (!request.quantity().equals(workOrder.getQuantity())) {
        workOrder.setQuantity(request.quantity());
        quantityChanged = true;
      }
    }
    if (request.dueBy() != null) {
      workOrder.setDueBy(request.dueBy());
    }
    if (request.notes() != null) {
      String trimmed = request.notes().trim();
      workOrder.setNotes(trimmed.isEmpty() ? null : trimmed);
    }

    workOrderRepository.save(workOrder);

    if (quantityChanged) {
      recalculateExpectedQuantities(workOrder);
    }

    if (request.reconciliations() != null && !request.reconciliations().isEmpty()) {
      applyReconciliationUpdates(workOrder, request.reconciliations());
    }

    return toResponseDto(workOrder);
  }

  @Transactional
  public WorkOrderWithReconciliationsResponseDto updateReconciliations(
          Long id, List<UpdateWorkOrderReconciliationRequestDto> updates) {
    WorkOrder workOrder = getWorkOrderOrThrow(id);
    applyReconciliationUpdates(workOrder, updates);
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
              .ifPresent(component -> bomQtyByComponentId.put(component.getId(), bomItem.getQuantity()));
    }

    BigDecimal orderQty = BigDecimal.valueOf(workOrder.getQuantity());
    List<WorkOrderReconciliation> reconciliations =
            workOrderReconciliationRepository.findByWorkOrderNumberOrderByIdAsc(
                    workOrder.getWorkOrderNumber());

    for (WorkOrderReconciliation rec : reconciliations) {
      BigDecimal perUnitQty = bomQtyByComponentId.get(rec.getComponentItemId());
      if (perUnitQty != null) {
        rec.setExpectedQuantity(perUnitQty.multiply(orderQty));
      }
    }

    workOrderReconciliationRepository.saveAll(reconciliations);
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
                            Collectors.toMap(
                                    WorkOrderReconciliation::getComponentItemId, Function.identity()));

    for (UpdateWorkOrderReconciliationRequestDto req : updates) {
      if (req == null) {
        continue;
      }

      WorkOrderReconciliation target;
      if (req.reconciliationId() != null) {
        target = byId.get(req.reconciliationId());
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
      } else if (req.componentItemId() != null) {
        target = byComponentItemId.get(req.componentItemId());
        if (target == null) {
          throw new NoSuchElementException(
                  "Reconciliation for component item "
                          + req.componentItemId()
                          + " not found for work order "
                          + workOrder.getWorkOrderNumber());
        }
      } else {
        throw new IllegalArgumentException(
                "Each reconciliation update must specify reconciliationId or componentItemId");
      }

      if (req.actualQuantityUsed() != null) {
        if (req.actualQuantityUsed().compareTo(BigDecimal.ZERO) < 0) {
          throw new IllegalArgumentException("actualQuantityUsed must not be negative");
        }
        target.setActualQuantityUsed(req.actualQuantityUsed());
      }

      if (req.notes() != null) {
        String trimmed = req.notes().trim();
        target.setNotes(trimmed.isEmpty() ? null : trimmed);
      }
    }

    workOrderReconciliationRepository.saveAll(existing);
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
