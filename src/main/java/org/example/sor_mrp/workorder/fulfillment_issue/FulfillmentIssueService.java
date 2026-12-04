package org.example.sor_mrp.workorder.fulfillment_issue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.example.sor_mrp.item.Item;
import org.example.sor_mrp.item.ItemRepository;
import org.example.sor_mrp.shared.configuration.utils.JdbcPaginationHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class FulfillmentIssueService {

    private final FulfillmentIssueRepository fulfillmentIssueRepository;
    private final ItemRepository itemRepository;

    public FulfillmentIssueService(
            FulfillmentIssueRepository fulfillmentIssueRepository, ItemRepository itemRepository) {
        this.fulfillmentIssueRepository = fulfillmentIssueRepository;
        this.itemRepository = itemRepository;
    }

    public JdbcPaginationHelper.PaginatedResult<FulfillmentIssueResponseDto> getAll(
            Map<String, String> filters,
            String search,
            int page,
            int size,
            String sortBy,
            String sortDir) {
        int safePage = Math.max(page, 0);
        int safeSize = size > 0 ? Math.min(size, 100) : 20;
        Map<String, String> safeFilters = filters != null ? filters : Map.of();

        return fulfillmentIssueRepository.findAllFiltered(
                safeFilters, search, safePage, safeSize, sortBy, sortDir);
    }

    public List<FulfillmentIssueResponseDto> getByWorkOrderId(Long workOrderId) {
        List<FulfillmentIssue> issues =
                fulfillmentIssueRepository.findByWorkOrderIdOrderByCreatedAtAsc(workOrderId);
        if (issues.isEmpty()) {
            return List.of();
        }

        Set<Long> itemIds =
                issues.stream()
                        .map(FulfillmentIssue::getItemId)
                        .collect(Collectors.toSet());

        Map<Long, String> itemNumbersById =
                itemRepository.findAllById(itemIds).stream()
                        .collect(Collectors.toMap(Item::getId, Item::getItemNumber, (a, b) -> a));

        return issues.stream()
                .map(
                        issue ->
                                new FulfillmentIssueResponseDto(
                                        issue.getId(),
                                        issue.getWorkOrderId(),
                                        issue.getItemId(),
                                        itemNumbersById.get(issue.getItemId()),
                                        issue.getShortageQuantity(),
                                        issue.getNotes(),
                                        issue.getCreatedAt(),
                                        issue.getResolvedAt()))
                .toList();
    }
}
