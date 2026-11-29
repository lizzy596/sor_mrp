package org.example.sor_mrp.workorder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.example.sor_mrp.bom.bom_item.BomItem;
import org.example.sor_mrp.bom.bom_item.BomItemRepository;
import org.example.sor_mrp.item.Item;
import org.example.sor_mrp.item.ItemRepository;
import org.example.sor_mrp.shared.configuration.utils.JdbcPaginationHelper;
import org.example.sor_mrp.user.User;
import org.example.sor_mrp.user.UserRepository;
import org.example.sor_mrp.workorder.workorder_reconciliation.WorkOrderReconciliation;
import org.example.sor_mrp.workorder.workorder_reconciliation.WorkOrderReconciliationRepository;
import org.example.sor_mrp.workorder.workorder_reconciliation.WorkOrderReconciliationResponseDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class WorkOrderService {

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
        WorkOrderResponseDto workOrderDto = toResponseDto(workOrder);
        List<WorkOrderReconciliationResponseDto> reconciliations =
                workOrderReconciliationRepository
                        .findByWorkOrderNumberOrderByIdAsc(workOrder.getWorkOrderNumber())
                        .stream()
                        .map(WorkOrderReconciliationResponseDto::from)
                        .toList();

        return new WorkOrderWithReconciliationsResponseDto(workOrderDto, reconciliations);
    }

    public List<WorkOrderResponseDto> toResponseDtos(List<WorkOrder> workOrders) {
        if (workOrders == null || workOrders.isEmpty()) {
            return List.of();
        }

        Set<Long> targetItemIds = workOrders.stream()
                .map(WorkOrder::getTargetItemId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());

        Set<Long> userIds = workOrders.stream()
                .flatMap(wo -> Stream.of(wo.getAssignedTo(), wo.getCreatedBy()))
                .filter(id -> id != null)
                .collect(Collectors.toSet());

        Map<Long, String> itemNumberById = targetItemIds.isEmpty()
                ? Map.of()
                : itemRepository.findAllById(targetItemIds).stream()
                .collect(Collectors.toMap(Item::getId, Item::getItemNumber));

        Map<Long, String> userEmailById = userIds.isEmpty()
                ? Map.of()
                : userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getEmail));

        return workOrders.stream()
                .map(wo -> WorkOrderResponseDto.from(
                        wo,
                        itemNumberById.get(wo.getTargetItemId()),
                        wo.getAssignedTo() != null ? userEmailById.get(wo.getAssignedTo()) : null,
                        wo.getCreatedBy() != null ? userEmailById.get(wo.getCreatedBy()) : null))
                .toList();
    }

    private static final DateTimeFormatter WO_DATE_FORMAT = DateTimeFormatter.BASIC_ISO_DATE;

    private String generateWorkOrderNumber() {
        String datePart = LocalDate.now().format(WO_DATE_FORMAT);
        String suffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return "WO-" + datePart + "-" + suffix;
    }

    @Transactional
    public WorkOrderResponseDto create(CreateWorkOrderRequestDto request, Long createdBy) {



        String generatedWorkOrderNumber = generateWorkOrderNumber();
        Item targetItem = itemRepository.findById(request.targetItemId())
                .orElseThrow(() -> new NoSuchElementException("Item not found: " + request.targetItemId()));


        WorkOrder entity = new WorkOrder(
                generatedWorkOrderNumber,
                request.status() != null ? request.status() : WorkOrder.Status.PLANNED,
                request.targetItemId(),
                request.quantity(),
                request.assignedTo(),
                createdBy,
                request.dueBy()
        );
        WorkOrder saved = workOrderRepository.save(entity);

        List<BomItem> bomItems =
                bomItemRepository.findByParentItemNumber(targetItem.getItemNumber());

        BigDecimal orderQty = BigDecimal.valueOf(saved.getQuantity());
        List<WorkOrderReconciliation> rows = bomItems.stream()
                .map(bomItem -> {
                    Item componentItem = itemRepository.findByItemNumber(bomItem.getChildItemNumber())
                            .orElseThrow(() -> new NoSuchElementException(
                                    "Component item not found: " + bomItem.getChildItemNumber()));
                    BigDecimal expectedQty = bomItem.getQuantity().multiply(orderQty);
                    return new WorkOrderReconciliation(
                            saved.getWorkOrderNumber(),
                            saved.getTargetItemId(),
                            componentItem.getId(),
                            expectedQty
                    );
                })
                .toList();

        workOrderReconciliationRepository.saveAll(rows);

        String assignedToEmail = resolveUserEmail(saved.getAssignedTo());
        String createdByEmail = resolveUserEmail(saved.getCreatedBy());
        return WorkOrderResponseDto.from(saved, targetItem.getItemNumber(), assignedToEmail, createdByEmail);
    }

    @Transactional
    public WorkOrderResponseDto update(Long id, UpdateWorkOrderRequestDto request) {
        WorkOrder workOrder = getWorkOrderOrThrow(id);

        if (request.assignedTo() != null) {
            workOrder.setAssignedTo(request.assignedTo());
        }
        if (request.status() != null) {
            workOrder.setStatus(request.status());
        }
        if (request.quantity() != null) {
            workOrder.setQuantity(request.quantity());
        }
        if (request.dueBy() != null) {
            workOrder.setDueBy(request.dueBy());
        }

        return toResponseDto(workOrder);
    }

    @Transactional
    public WorkOrderResponseDto updateStatus(Long id, WorkOrder.Status status) {
        WorkOrder workOrder = getWorkOrderOrThrow(id);
        workOrder.setStatus(status);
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

    private WorkOrder getWorkOrderOrThrow(Long id) {
        return workOrderRepository.findById(id)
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
        return itemRepository.findById(targetItemId)
                .map(Item::getItemNumber)
                .orElse(null);
    }

    private String resolveUserEmail(Long userId) {
        if (userId == null) {
            return null;
        }
        return userRepository.findById(userId)
                .map(User::getEmail)
                .orElse(null);
    }
}
