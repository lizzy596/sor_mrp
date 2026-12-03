package org.example.sor_mrp.workorder.fulfillment_issue;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "fulfillment_issue")
public class FulfillmentIssue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "work_order_id", nullable = false)
    private Long workOrderId;

    @Column(name = "item_id", nullable = false)
    private Long itemId;

    @Column(name = "shortage_qty", precision = 12, scale = 3, nullable = false)
    private BigDecimal shortageQty;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    public FulfillmentIssue() {}

    public FulfillmentIssue(
            Long id,
            Long workOrderId,
            Long itemId,
            BigDecimal shortageQty,
            String notes,
            Instant createdAt,
            Instant resolvedAt) {
        this.id = id;
        this.workOrderId = workOrderId;
        this.itemId = itemId;
        this.shortageQty = shortageQty;
        this.notes = notes;
        this.createdAt = createdAt;
        this.resolvedAt = resolvedAt;
    }

    public boolean isResolved() {
        return resolvedAt != null;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getWorkOrderId() {
        return workOrderId;
    }

    public void setWorkOrderId(Long workOrderId) {
        this.workOrderId = workOrderId;
    }

    public Long getItemId() {
        return itemId;
    }

    public void setItemId(Long itemId) {
        this.itemId = itemId;
    }

    public BigDecimal getShortageQty() {
        return shortageQty;
    }

    public void setShortageQty(BigDecimal shortageQty) {
        this.shortageQty = shortageQty;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(Instant resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof FulfillmentIssue that)) {
            return false;
        }
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "FulfillmentIssue{"
                + "id="
                + id
                + ", workOrderId="
                + workOrderId
                + ", itemId="
                + itemId
                + ", shortageQty="
                + shortageQty
                + ", notes='"
                + notes
                + '\''
                + ", createdAt="
                + createdAt
                + ", resolvedAt="
                + resolvedAt
                + '}';
    }
}
