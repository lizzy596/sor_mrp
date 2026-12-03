CREATE TABLE IF NOT EXISTS fulfillment_issue (
                                                 id            BIGSERIAL      PRIMARY KEY,
                                                 work_order_id BIGINT         NOT NULL,
                                                 item_id       BIGINT         NOT NULL,
                                                 shortage_qty  NUMERIC(12, 3) NOT NULL,
                                                 notes         TEXT,
                                                 created_at    TIMESTAMPTZ    NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                                 resolved_at   TIMESTAMPTZ,

                                                 CONSTRAINT fk_fulfillment_issue_work_order
                                                     FOREIGN KEY (work_order_id) REFERENCES work_order (id) ON DELETE CASCADE,
                                                 CONSTRAINT fk_fulfillment_issue_item
                                                     FOREIGN KEY (item_id) REFERENCES items (id) ON DELETE RESTRICT,
                                                 CONSTRAINT chk_fulfillment_issue_shortage_qty_positive
                                                     CHECK (shortage_qty > 0)
);

-- Indexes for foreign keys and common lookups
CREATE INDEX IF NOT EXISTS idx_fulfillment_issue_work_order_id
    ON fulfillment_issue (work_order_id);

CREATE INDEX IF NOT EXISTS idx_fulfillment_issue_item_id
    ON fulfillment_issue (item_id);

CREATE INDEX IF NOT EXISTS idx_fulfillment_issue_created_at
    ON fulfillment_issue (created_at DESC);

CREATE INDEX IF NOT EXISTS idx_fulfillment_issue_unresolved
    ON fulfillment_issue (work_order_id)
    WHERE resolved_at IS NULL;