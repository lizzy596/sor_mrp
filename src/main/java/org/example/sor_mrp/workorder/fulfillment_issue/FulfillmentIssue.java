import java.time.Instant;
import java.util.Objects;

public class FulfillmentIssue {

    private Long id;
    private Long workOrderId;
    private Long itemId;
    private String notes;
    private Instant createdAt;
    private Instant resolvedAt;

    public FulfillmentIssue() {
    }

    public FulfillmentIssue(Long id, Long workOrderId, Long itemId, String notes, Instant createdAt, Instant resolvedAt) {
        this.id = id;
        this.workOrderId = workOrderId;
        this.itemId = itemId;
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
        if (this == o) return true;
        if (!(o instanceof FulfillmentIssue that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "FulfillmentIssue{" +
                "id=" + id +
                ", workOrderId=" + workOrderId +
                ", itemId=" + itemId +
                ", notes='" + notes + '\'' +
                ", createdAt=" + createdAt +
                ", resolvedAt=" + resolvedAt +
                '}';
    }
}
