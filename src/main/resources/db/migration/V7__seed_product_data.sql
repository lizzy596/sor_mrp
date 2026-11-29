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
      ('Liz', 'beam', 'liz@aol.com', '$2a$10$o9hxCSvkCYTfF/IZOM/osO9RFX85WQcVp8GDlg2QS5DP5nlNLN1D6', 'email', 'systemAdmin', TRUE)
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
      ('FG-choc-cake', 18, 'chocolate cake', 'FINAL'),
      ('FG-sd-bread', 12, 'sourdough bread', 'FINAL'),
      ('FG-czr-salad', 25, 'caesar salad', 'FINAL'),

      -- Subassemblies / Prep Components (COMPONENT)
      ('SA-choc-frosting', 40, 'chocolate frosting', 'COMPONENT'),
      ('SA-bread-starter', 35, 'sourdough starter', 'COMPONENT'),
      ('SA-czr-dressing', 50, 'caesar dressing', 'COMPONENT'),
      ('SA-czr-croutons', 60, 'caesar salad croutons', 'COMPONENT'),

      -- Raw / Base Materials (BASE)
      ('RM-flour', 1200, 'flour', 'BASE'),
      ('RM-egg', 300, 'egg', 'BASE'),
      ('RM-sugar', 450, 'sugar', 'BASE'),
      ('RM-yeast', 240, 'yeast', 'BASE'),
      ('RM-salt', 500, 'salt', 'BASE'),
      ('RM-water', 2500, 'filtered water', 'BASE'),
      ('RM-lettuce', 4000, 'romaine lettuce', 'BASE'),
      ('RM-parmesan', 350, 'parmesan cheese', 'BASE'),
      ('RM-oil', 4000, 'olive oil', 'BASE'),
      ('RM-anchovies', 350, 'anchovies', 'BASE'),
      ('RM-crusty-bread', 350, 'crusty bread', 'BASE'),
      ('RM-seasoning', 4000, 'seasoning', 'BASE'),
      ('RM-butter', 350, 'butter', 'BASE')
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
      ('FG-choc-cake', 'RM-sugar', 1.5000),
      ('FG-choc-cake', 'RM-egg', 3.0000),
      ('FG-choc-cake', 'RM-butter', 1.0000),

      -- SA-choc-frosting (Chocolate Frosting) BOM lines
      ('SA-choc-frosting', 'RM-butter', 1.0000),
      ('SA-choc-frosting', 'RM-sugar', 2.0000),

      -- FG-sd-bread (Sourdough Bread) BOM lines
      ('FG-sd-bread', 'SA-bread-starter', 1.0000),
      ('FG-sd-bread', 'RM-flour', 4.0000),
      ('FG-sd-bread', 'RM-water', 3.0000),
      ('FG-sd-bread', 'RM-salt', 0.1000),

      -- SA-bread-starter (Sourdough Starter) BOM lines
      ('SA-bread-starter', 'RM-flour', 1.0000),
      ('SA-bread-starter', 'RM-water', 1.0000),
      ('SA-bread-starter', 'RM-yeast', 0.0500),

      -- FG-czr-salad (Caesar Salad) BOM lines
      ('FG-czr-salad', 'RM-lettuce', 2.0000),
      ('FG-czr-salad', 'SA-czr-dressing', 1.0000),
      ('FG-czr-salad', 'SA-czr-croutons', 1.0000),
      ('FG-czr-salad', 'RM-parmesan', 0.5000),

      -- SA-czr-dressing (Caesar Dressing) BOM lines
      ('SA-czr-dressing', 'RM-oil', 1.0000),
      ('SA-czr-dressing', 'RM-anchovies', 0.2500),
      ('SA-czr-dressing', 'RM-egg', 1.0000),

      -- SA-czr-croutons (Caesar Salad Croutons) BOM lines
      ('SA-czr-croutons', 'RM-crusty-bread', 1.0000),
      ('SA-czr-croutons', 'RM-oil', 0.2500),
      ('SA-czr-croutons', 'RM-seasoning', 0.1000)
ON CONFLICT (parent_item_number, child_item_number) DO NOTHING;