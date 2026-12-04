-- ==========================================
-- 1. SEED USERS
-- ==========================================
INSERT INTO users (
    first_name,
    last_name,
    email,
    password,
    auth_type,
    role,
    is_email_verified
) VALUES
      ('Elena', 'Rostova', 'elena.rostova@mrp.io', '$2b$12$examplehashedpasswordvalue001', 'LOCAL', 'admin', TRUE),
      ('Marcus', 'Vance', 'marcus.vance@mrp.io', '$2b$12$examplehashedpasswordvalue002', 'LOCAL', 'user', TRUE),
      ('Priya', 'Nair', 'priya.nair@mrp.io', '$2b$12$examplehashedpasswordvalue003', 'OAUTH_GOOGLE', 'user', TRUE),
      ('Devon', 'Brooks', 'devon.brooks@mrp.io', '$2b$12$examplehashedpasswordvalue004', 'LOCAL', 'user', TRUE),
      ('Hannah', 'Lindqvist', 'hannah.lindqvist@mrp.io', NULL, 'OAUTH_GITHUB', 'user', FALSE),
      ('Liz', 'beam', 'lize@aol.com', '$2a$10$o9hxCSvkCYTfF/IZOM/osO9RFX85WQcVp8GDlg2QS5DP5nlNLN1D6', 'email', 'systemAdmin', TRUE)
ON CONFLICT (email) DO NOTHING;


-- ==========================================
-- 2. SEED ITEMS
-- Types: 'BASE', 'COMPONENT', 'FINAL', 'PACKAGING', 'MRO'
-- ==========================================
INSERT INTO items (
    item_number,
    quantity,
    description,
    item_type
) VALUES
      -- Finished Goods (FINAL)
      ('FG-choc-cake', 10, 'chocolate cake', 'FINAL'),
      ('FG-sd-bread', 3, 'sourdough bread', 'FINAL'),
      ('FG-czr-salad', 5, 'caesar salad', 'FINAL'),

      -- Subassemblies / Prep Components (COMPONENT)
      ('SA-choc-frosting', 4, 'chocolate frosting', 'COMPONENT'),
      ('SA-bread-starter', 6, 'sourdough starter', 'COMPONENT'),
      ('SA-czr-dressing', 13, 'caesar dressing', 'COMPONENT'),
      ('SA-czr-croutons', 10, 'caesar salad croutons', 'COMPONENT'),

      -- Raw / Base Materials (BASE)
      ('RM-flour', 12, 'flour', 'BASE'),
      ('RM-egg', 3, 'egg', 'BASE'),
      ('RM-sugar', 4, 'sugar', 'BASE'),
      ('RM-yeast', 2, 'yeast', 'BASE'),
      ('RM-salt', 5, 'salt', 'BASE'),
      ('RM-water', 12, 'filtered water', 'BASE'),
      ('RM-lettuce', 4, 'romaine lettuce', 'BASE'),
      ('RM-parmesan', 3, 'parmesan cheese', 'BASE'),
      ('RM-oil', 4, 'olive oil', 'BASE'),
      ('RM-anchovies', 3, 'anchovies', 'BASE'),
      ('RM-crusty-bread', 3, 'crusty bread', 'BASE'),
      ('RM-seasoning', 4, 'seasoning', 'BASE'),
      ('RM-butter', 3, 'butter', 'BASE')
ON CONFLICT (item_number) DO NOTHING;


-- ==========================================
-- 3. SEED BILL OF MATERIALS HEADERS
-- Trigger trg_validate_bom_product enforces item_type IN ('FINAL', 'COMPONENT')
-- ==========================================
INSERT INTO bill_of_materials (
    product_number,
    product_description
) VALUES
      ('FG-choc-cake', 'chocolate cake'),
      ('FG-sd-bread', 'sourdough bread'),
      ('FG-czr-salad', 'caesar salad'),
      ('SA-choc-frosting', 'chocolate frosting'),
      ('SA-bread-starter', 'sourdough starter'),
      ('SA-czr-dressing', 'caesar dressing'),
      ('SA-czr-croutons', 'caesar salad croutons')
ON CONFLICT (product_number) DO NOTHING;


-- ==========================================
-- 4. SEED BILL OF MATERIALS ITEMS (LINES)
-- ==========================================
INSERT INTO bill_of_materials_item (
    parent_item_number,
    child_item_number,
    quantity
) VALUES
      -- FG-choc-cake (Chocolate Cake) BOM lines
      ('FG-choc-cake', 'SA-choc-frosting', 1.0000),
      ('FG-choc-cake', 'RM-flour', 2.0000),
      ('FG-choc-cake', 'RM-sugar', 1.0000),
      ('FG-choc-cake', 'RM-egg', 3.0000),
      ('FG-choc-cake', 'RM-butter', 1.0000),

      -- SA-choc-frosting (Chocolate Frosting) BOM lines
      ('SA-choc-frosting', 'RM-butter', 1.0000),
      ('SA-choc-frosting', 'RM-sugar', 2.0000),

      -- FG-sd-bread (Sourdough Bread) BOM lines
      ('FG-sd-bread', 'SA-bread-starter', 1.0000),
      ('FG-sd-bread', 'RM-flour', 4.0000),
      ('FG-sd-bread', 'RM-water', 3.0000),
      ('FG-sd-bread', 'RM-salt', 1.0000),

      -- SA-bread-starter (Sourdough Starter) BOM lines
      ('SA-bread-starter', 'RM-flour', 1.0000),
      ('SA-bread-starter', 'RM-water', 1.0000),
      ('SA-bread-starter', 'RM-yeast', 2.0000),

      -- FG-czr-salad (Caesar Salad) BOM lines
      ('FG-czr-salad', 'RM-lettuce', 2.0000),
      ('FG-czr-salad', 'SA-czr-dressing', 1.0000),
      ('FG-czr-salad', 'SA-czr-croutons', 1.0000),
      ('FG-czr-salad', 'RM-parmesan', 1.0000),

      -- SA-czr-dressing (Caesar Dressing) BOM lines
      ('SA-czr-dressing', 'RM-oil', 1.0000),
      ('SA-czr-dressing', 'RM-anchovies', 2.0000),
      ('SA-czr-dressing', 'RM-egg', 1.0000),

      -- SA-czr-croutons (Caesar Salad Croutons) BOM lines
      ('SA-czr-croutons', 'RM-crusty-bread', 1.0000),
      ('SA-czr-croutons', 'RM-oil', 2.0000),
      ('SA-czr-croutons', 'RM-seasoning', 1.0000)
ON CONFLICT (parent_item_number, child_item_number) DO NOTHING;


-- ==========================================
-- 5. SEED WORK ORDERS
-- ==========================================
INSERT INTO work_order (
    work_order_number,
    status,
    issues,
    target_item_id,
    quantity,
    assigned_to,
    created_by,
    due_by,
    notes
)
SELECT
    v.work_order_number,
    v.status,
    0,
    i.id,
    v.quantity,
    assignee.id,
    creator.id,
    v.due_by,
    v.notes
FROM (
         VALUES
             ('WO-SEED-0001', 'PLANNED', 'FG-choc-cake', 1, 'marcus.vance@mrp.io', 'elena.rostova@mrp.io', DATE '2027-11-16', 'Seeded planned work order for chocolate cake'),
             ('WO-SEED-0002', 'PLANNED', 'FG-sd-bread',  2, 'marcus.vance@mrp.io', 'elena.rostova@mrp.io', DATE '2027-10-16', 'Seeded planned work order for sourdough bread')
     ) AS v(work_order_number, status, target_item_number, quantity, assigned_email, creator_email, due_by, notes)
         JOIN items i ON i.item_number = v.target_item_number
         JOIN users creator ON creator.email = v.creator_email
         LEFT JOIN users assignee ON assignee.email = v.assigned_email
ON CONFLICT (work_order_number) DO NOTHING;