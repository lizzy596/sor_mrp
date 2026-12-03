package org.example.sor_mrp.item;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.example.sor_mrp.shared.configuration.utils.JdbcPaginationHelper;
import org.example.sor_mrp.workorder.WorkOrder;
import org.example.sor_mrp.workorder.WorkOrderRepository;
import org.example.sor_mrp.workorder.fulfillment_issue.FulfillmentIssue;
import org.example.sor_mrp.workorder.fulfillment_issue.FulfillmentIssueRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ItemService {

  private final ItemRepository itemRepository;
  private final FulfillmentIssueRepository fulfillmentIssueRepository;
  private final WorkOrderRepository workOrderRepository;

  public ItemService(
          ItemRepository itemRepository,
          FulfillmentIssueRepository fulfillmentIssueRepository,
          WorkOrderRepository workOrderRepository) {
    this.itemRepository = itemRepository;
    this.fulfillmentIssueRepository = fulfillmentIssueRepository;
    this.workOrderRepository = workOrderRepository;
  }

  public Item createItem(CreateItemRequestDto request) {
    // 1. Check if an item with the same item number already exists
    if (itemRepository.findByItemNumber(request.getItemNumber()).isPresent()) {
      throw new IllegalStateException("Item number already exists: " + request.getItemNumber());
    }

    // 2. Map DTO to Domain Model
    Item item = new Item();
    item.setItemNumber(request.getItemNumber());
    item.setItemType(request.getItemType() != null ? request.getItemType() : ItemType.BASE);
    item.setQuantity(request.getQuantity());
    item.setDescription(request.getDescription());

    // 3. Save via repository
    return itemRepository.save(item);
  }

  public Optional<Item> getItemById(Long id) {
    return itemRepository.findById(id);
  }

  public Optional<Item> getItemByItemNumber(String itemNumber) {
    return itemRepository.findByItemNumber(itemNumber);
  }

  @Transactional
  public Item replenishItem(Long itemId, int addedQuantity) {
    if (addedQuantity <= 0) {
      throw new IllegalArgumentException("addedQuantity must be greater than 0");
    }

    Item item =
            itemRepository
                    .findById(itemId)
                    .orElseThrow(() -> new NoSuchElementException("Item not found: " + itemId));

    int currentStock = item.getQuantity() != null ? item.getQuantity() : 0;
    int totalAvailable = currentStock + addedQuantity;

    List<FulfillmentIssue> openIssues =
            fulfillmentIssueRepository.findByItemIdAndResolvedAtIsNullOrderByCreatedAtAsc(itemId);

    Instant now = Instant.now();
    Map<Long, Integer> resolvedCountByWorkOrderId = new HashMap<>();
    List<FulfillmentIssue> issuesToSave = new ArrayList<>();

    for (FulfillmentIssue issue : openIssues) {
      int needed = issue.getShortageQuantity() != null ? issue.getShortageQuantity() : 0;
      if (needed > 0 && totalAvailable >= needed) {
        totalAvailable -= needed;
        issue.setShortageQuantity(0);
        issue.setResolvedAt(now);
        issuesToSave.add(issue);
        resolvedCountByWorkOrderId.merge(issue.getWorkOrderId(), 1, Integer::sum);
      }
    }

    item.setQuantity(totalAvailable);
    Item savedItem = itemRepository.save(item);

    if (!issuesToSave.isEmpty()) {
      fulfillmentIssueRepository.saveAll(issuesToSave);
    }

    if (!resolvedCountByWorkOrderId.isEmpty()) {
      List<WorkOrder> workOrders = workOrderRepository.findAllById(resolvedCountByWorkOrderId.keySet());
      for (WorkOrder workOrder : workOrders) {
        int resolvedCount = resolvedCountByWorkOrderId.getOrDefault(workOrder.getId(), 0);
        int currentIssues = workOrder.getIssues() != null ? workOrder.getIssues() : 0;
        workOrder.setIssues(Math.max(0, currentIssues - resolvedCount));
      }
      workOrderRepository.saveAll(workOrders);
    }

    return savedItem;
  }

  public Item updateItemById(Long id, UpdateItemRequestDto request) {
    // 1. Ensure the item exists before updating
    Item existingItem =
            itemRepository
                    .findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Item not found with id: " + id));

    // 2. If the item number is being changed, check that the new number isn't already taken
    if (!existingItem.getItemNumber().equals(request.getItemNumber())) {
      if (itemRepository.findByItemNumber(request.getItemNumber()).isPresent()) {
        throw new IllegalStateException("Item number already exists: " + request.getItemNumber());
      }
    }

    // 3. Update fields from the request DTO
    existingItem.setItemNumber(request.getItemNumber());
    existingItem.setItemType(request.getItemType());
    existingItem.setQuantity(request.getQuantity());
    existingItem.setDescription(request.getDescription());

    // FIXED: Use itemRepository.save() for Hibernate updates since the entity has an ID
    return itemRepository.save(existingItem);
  }

  public void deleteItemById(Long id) {
    if (itemRepository.findById(id).isEmpty()) {
      throw new IllegalArgumentException("Item not found with id: " + id);
    }
    itemRepository.deleteById(id);
  }

  public JdbcPaginationHelper.PaginatedResult<Item> queryItems(
          Map<String, String> filters,
          String search,
          int page,
          int size,
          String sortBy,
          String sortDir) {
    // Adjust for 0-indexed pages if client sends 1-indexed (e.g., page=1 becomes 0)
    int pageIndex = Math.max(0, page - 1);
    return itemRepository.findAllFiltered(filters, search, pageIndex, size, sortBy, sortDir);
  }
}
