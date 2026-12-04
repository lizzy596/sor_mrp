package org.example.sor_mrp.workorder.fulfillment_issue;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FulfillmentIssueRepository
        extends JpaRepository<FulfillmentIssue, Long>, FulfillmentIssueRepositoryCustom {

  List<FulfillmentIssue> findByWorkOrderIdOrderByCreatedAtAsc(Long workOrderId);

  List<FulfillmentIssue> findByItemIdAndResolvedAtIsNullOrderByCreatedAtAsc(Long itemId);

  List<FulfillmentIssue> findByResolvedAtIsNullOrderByCreatedAtAsc();
}
