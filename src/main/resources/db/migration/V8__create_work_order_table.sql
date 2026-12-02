CREATE TABLE IF NOT EXISTS work_order (
                                          id                BIGSERIAL    PRIMARY KEY,
                                          work_order_number VARCHAR(64)  NOT NULL,
                                          status            VARCHAR(32)  NOT NULL,
                                          is_issue          BOOLEAN      NOT NULL DEFAULT FALSE,
                                          target_item_id    BIGINT       NOT NULL,
                                          quantity          INTEGER      NOT NULL,
                                          assigned_to       BIGINT,
                                          created_by        BIGINT       NOT NULL,
                                          due_by            DATE,
                                          completed_at      TIMESTAMPTZ,
                                          notes             TEXT,
                                          created_at        TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                          updated_at        TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                          CONSTRAINT uq_work_order_number UNIQUE (work_order_number),
                                          CONSTRAINT chk_work_order_quantity_positive CHECK (quantity > 0),
                                          CONSTRAINT chk_work_order_status CHECK (
                                              status IN ('PLANNED', 'RELEASED', 'IN_PROGRESS', 'ON_HOLD', 'COMPLETED', 'CANCELLED')
                                              ),
                                          CONSTRAINT fk_work_order_target_item
                                              FOREIGN KEY (target_item_id) REFERENCES items (id) ON DELETE RESTRICT,
                                          CONSTRAINT fk_work_order_assigned_to
                                              FOREIGN KEY (assigned_to) REFERENCES users (id) ON DELETE SET NULL,
                                          CONSTRAINT fk_work_order_created_by
                                              FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE RESTRICT
);

-- Indexes for foreign keys and common lookups
CREATE INDEX IF NOT EXISTS idx_work_order_status
    ON work_order (status);

CREATE INDEX IF NOT EXISTS idx_work_order_target_item_id
    ON work_order (target_item_id);

CREATE INDEX IF NOT EXISTS idx_work_order_assigned_to
    ON work_order (assigned_to)
    WHERE assigned_to IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_work_order_created_by
    ON work_order (created_by);

CREATE INDEX IF NOT EXISTS idx_work_order_created_at
    ON work_order (created_at DESC);

CREATE INDEX IF NOT EXISTS idx_work_order_due_by
    ON work_order (due_by)
    WHERE due_by IS NOT NULL;

CREATE OR REPLACE FUNCTION set_updated_at()
    RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_work_order_updated_at ON work_order;

CREATE TRIGGER trg_work_order_updated_at
    BEFORE UPDATE ON work_order
    FOR EACH ROW
EXECUTE FUNCTION set_updated_at();


-- CREATE TABLE IF NOT EXISTS work_order (
--                                           id                BIGSERIAL    PRIMARY KEY,
--                                           work_order_number VARCHAR(64)  NOT NULL,
--     status            VARCHAR(32)  NOT NULL,
--     target_item_id    BIGINT       NOT NULL,
--     quantity          INTEGER      NOT NULL,
--     assigned_to       BIGINT,
--     created_by        BIGINT       NOT NULL,
--     due_by            TIMESTAMPTZ,
--     created_at        TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
--     updated_at        TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
--
--     CONSTRAINT uq_work_order_number UNIQUE (work_order_number),
--     CONSTRAINT chk_work_order_quantity_positive CHECK (quantity > 0),
--     CONSTRAINT chk_work_order_status CHECK (
--                                                status IN ('PLANNED', 'RELEASED', 'IN_PROGRESS', 'ON_HOLD', 'COMPLETED', 'CANCELLED')
--     ),
--     CONSTRAINT fk_work_order_target_item
--     FOREIGN KEY (target_item_id) REFERENCES items (id) ON DELETE RESTRICT,
--     CONSTRAINT fk_work_order_assigned_to
--     FOREIGN KEY (assigned_to) REFERENCES users (id) ON DELETE SET NULL,
--     CONSTRAINT fk_work_order_created_by
--     FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE RESTRICT
--     );
--
-- -- Indexes for foreign keys and common lookups
-- CREATE INDEX IF NOT EXISTS idx_work_order_status
--     ON work_order (status);
--
-- CREATE INDEX IF NOT EXISTS idx_work_order_target_item_id
--     ON work_order (target_item_id);
--
-- CREATE INDEX IF NOT EXISTS idx_work_order_assigned_to
--     ON work_order (assigned_to)
--     WHERE assigned_to IS NOT NULL;
--
-- CREATE INDEX IF NOT EXISTS idx_work_order_created_by
--     ON work_order (created_by);
--
-- CREATE INDEX IF NOT EXISTS idx_work_order_created_at
--     ON work_order (created_at DESC);
--
-- CREATE INDEX IF NOT EXISTS idx_work_order_due_by
--     ON work_order (due_by)
--     WHERE due_by IS NOT NULL;
--
-- CREATE OR REPLACE FUNCTION set_updated_at()
-- RETURNS TRIGGER AS $$
-- BEGIN
--     NEW.updated_at = CURRENT_TIMESTAMP;
-- RETURN NEW;
-- END;
-- $$ LANGUAGE plpgsql;
--
-- DROP TRIGGER IF EXISTS trg_work_order_updated_at ON work_order;
--
-- CREATE TRIGGER trg_work_order_updated_at
--     BEFORE UPDATE ON work_order
--     FOR EACH ROW
--     EXECUTE FUNCTION set_updated_at();