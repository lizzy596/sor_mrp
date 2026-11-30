CREATE TABLE IF NOT EXISTS work_order_reconciliation (
                                                         id                   BIGSERIAL       PRIMARY KEY,
                                                         work_order_number    VARCHAR(64)     NOT NULL,
                                                         target_item_id       BIGINT          NOT NULL,
                                                         component_item_id    BIGINT          NOT NULL,
                                                         expected_quantity    NUMERIC(14, 4)  NOT NULL,
                                                         actual_quantity_used NUMERIC(14, 4),
                                                         notes                TEXT,
                                                         created_at           TIMESTAMPTZ     NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                                         updated_at           TIMESTAMPTZ     NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                                         CONSTRAINT uq_work_order_reconciliation_wo_component
                                                             UNIQUE (work_order_number, component_item_id),
                                                         CONSTRAINT chk_work_order_reconciliation_expected_nonneg
                                                             CHECK (expected_quantity >= 0),
                                                         CONSTRAINT chk_work_order_reconciliation_actual_nonneg
                                                             CHECK (actual_quantity_used IS NULL OR actual_quantity_used >= 0),
                                                         CONSTRAINT fk_work_order_reconciliation_work_order_number
                                                             FOREIGN KEY (work_order_number) REFERENCES work_order (work_order_number)
                                                                 ON UPDATE CASCADE ON DELETE CASCADE,
                                                         CONSTRAINT fk_work_order_reconciliation_target_item
                                                             FOREIGN KEY (target_item_id) REFERENCES items (id)
                                                                 ON DELETE RESTRICT,
                                                         CONSTRAINT fk_work_order_reconciliation_component_item
                                                             FOREIGN KEY (component_item_id) REFERENCES items (id)
                                                                 ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_wo_reconciliation_work_order_number
    ON work_order_reconciliation (work_order_number);

CREATE INDEX IF NOT EXISTS idx_wo_reconciliation_target_item_id
    ON work_order_reconciliation (target_item_id);

CREATE INDEX IF NOT EXISTS idx_wo_reconciliation_component_item_id
    ON work_order_reconciliation (component_item_id);

DROP TRIGGER IF EXISTS trg_work_order_reconciliation_updated_at ON work_order_reconciliation;

CREATE TRIGGER trg_work_order_reconciliation_updated_at
    BEFORE UPDATE ON work_order_reconciliation
    FOR EACH ROW
EXECUTE FUNCTION set_updated_at();


-- CREATE TABLE IF NOT EXISTS work_order_reconciliation (
--                                                          id                   BIGSERIAL       PRIMARY KEY,
--                                                          work_order_number    VARCHAR(64)     NOT NULL,
--                                                          target_item_id       BIGINT          NOT NULL,
--                                                          component_item_id    BIGINT          NOT NULL,
--                                                          expected_quantity    NUMERIC(14, 4)  NOT NULL,
--                                                          actual_quantity_used NUMERIC(14, 4),
--                                                          completed_at         TIMESTAMPTZ,
--                                                          completed_by         BIGINT,
--                                                          notes                TEXT,
--                                                          created_at           TIMESTAMPTZ     NOT NULL DEFAULT CURRENT_TIMESTAMP,
--                                                          updated_at           TIMESTAMPTZ     NOT NULL DEFAULT CURRENT_TIMESTAMP,
--
--                                                          CONSTRAINT uq_work_order_reconciliation_wo_component
--                                                              UNIQUE (work_order_number, component_item_id),
--                                                          CONSTRAINT chk_work_order_reconciliation_expected_nonneg
--                                                              CHECK (expected_quantity >= 0),
--                                                          CONSTRAINT chk_work_order_reconciliation_actual_nonneg
--                                                              CHECK (actual_quantity_used IS NULL OR actual_quantity_used >= 0),
--                                                          CONSTRAINT fk_work_order_reconciliation_work_order_number
--                                                              FOREIGN KEY (work_order_number) REFERENCES work_order (work_order_number)
--                                                                  ON UPDATE CASCADE ON DELETE CASCADE,
--                                                          CONSTRAINT fk_work_order_reconciliation_target_item
--                                                              FOREIGN KEY (target_item_id) REFERENCES items (id)
--                                                                  ON DELETE RESTRICT,
--                                                          CONSTRAINT fk_work_order_reconciliation_component_item
--                                                              FOREIGN KEY (component_item_id) REFERENCES items (id)
--                                                                  ON DELETE RESTRICT,
--                                                          CONSTRAINT fk_work_order_reconciliation_completed_by
--                                                              FOREIGN KEY (completed_by) REFERENCES users (id)
--                                                                  ON DELETE SET NULL
-- );
--
-- CREATE INDEX IF NOT EXISTS idx_wo_reconciliation_work_order_number
--     ON work_order_reconciliation (work_order_number);
--
-- CREATE INDEX IF NOT EXISTS idx_wo_reconciliation_target_item_id
--     ON work_order_reconciliation (target_item_id);
--
-- CREATE INDEX IF NOT EXISTS idx_wo_reconciliation_component_item_id
--     ON work_order_reconciliation (component_item_id);
--
-- CREATE INDEX IF NOT EXISTS idx_wo_reconciliation_completed_at
--     ON work_order_reconciliation (completed_at)
--     WHERE completed_at IS NOT NULL;
--
-- DROP TRIGGER IF EXISTS trg_work_order_reconciliation_updated_at ON work_order_reconciliation;
--
-- CREATE TRIGGER trg_work_order_reconciliation_updated_at
--     BEFORE UPDATE ON work_order_reconciliation
--     FOR EACH ROW
-- EXECUTE FUNCTION set_updated_at();