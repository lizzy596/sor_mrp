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
      ('Elena', 'Rostova', 'elena.rostova@example-mrp.io', '$2b$12$examplehashedpasswordvalue001', 'LOCAL', 'admin', TRUE),
      ('Marcus', 'Vance', 'marcus.vance@example-mrp.io', '$2b$12$examplehashedpasswordvalue002', 'LOCAL', 'planner', TRUE),
      ('Priya', 'Nair', 'priya.nair@example-mrp.io', '$2b$12$examplehashedpasswordvalue003', 'OAUTH_GOOGLE', 'supervisor', TRUE),
      ('Devon', 'Brooks', 'devon.brooks@example-mrp.io', '$2b$12$examplehashedpasswordvalue004', 'LOCAL', 'operator', TRUE),
      ('Hannah', 'Lindqvist', 'hannah.lindqvist@example-mrp.io', NULL, 'OAUTH_GITHUB', 'user', FALSE)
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
      ('FG-1000', 18, 'Industrial Brushless Servo Actuator - 48V', 'FINAL'),
      ('FG-2000', 12, 'Smart Telemetry Gateway Controller - Gen 2', 'FINAL'),
      ('FG-3000', 25, 'Modular Aluminum DIN Rail Power Supply - 240W', 'FINAL'),

      -- Subassemblies (COMPONENT)
      ('SA-1100', 40, 'Pre-Wound Stator Coil Assembly', 'COMPONENT'),
      ('SA-1200', 35, 'CNC Machined Rotor Shaft & Bearing Hub', 'COMPONENT'),
      ('SA-2100', 50, 'Populated Main Control PCB Assembly', 'COMPONENT'),
      ('SA-3100', 60, 'High-Frequency Transformer & Heatsink Module', 'COMPONENT'),

      -- Raw / Base Materials (BASE)
      ('RM-0101', 1200, '20 AWG Magnet Wire - Class H Spool (m)', 'BASE'),
      ('RM-0102', 300, '6061-T6 Aluminum Billet Rod (kg)', 'BASE'),
      ('RM-0103', 450, 'Neodymium N52 Arc Magnet Set', 'BASE'),
      ('RM-0104', 240, '608-2RS Deep Groove Ball Bearing', 'BASE'),
      ('RM-0201', 500, '4-Layer FR4 Impedance-Controlled Bare PCB', 'BASE'),
      ('RM-0202', 2500, 'STM32H7 Microcontroller IC - LQFP100', 'BASE'),
      ('RM-0203', 4000, '0603 MLCC Ceramic Capacitor 100nF', 'BASE'),
      ('RM-0301', 350, 'Ferrite E-Core Set & Bobbin', 'BASE'),

      -- Packaging (PACKAGING)
      ('PKG-901', 500, 'Anti-Static ESD Shielding Bag - Medium', 'PACKAGING'),
      ('PKG-902', 320, 'Die-Cut Corrugated Shipping Carton', 'PACKAGING'),
      ('PKG-903', 800, 'Foam Corner Protector Insert', 'PACKAGING'),

      -- Maintenance, Repair & Operations (MRO)
      ('MRO-501', 45, 'Synthetic High-Temp Bearing Grease Tube', 'MRO'),
      ('MRO-502', 120, 'Lead-Free SAC305 Solder Paste Syringe', 'MRO'),
      ('MRO-503', 200, 'Kapton Polyimide High-Temp Masking Tape Roll', 'MRO')
    ON CONFLICT (item_number) DO NOTHING;


-- ==========================================
-- 3. SEED BILL OF MATERIALS HEADERS
-- Trigger trg_validate_bom_product enforces item_type IN ('FINAL', 'COMPONENT')
-- ==========================================
INSERT INTO bill_of_materials (
    product_number,
    product_description
) VALUES
      ('FG-1000', 'Primary BOM for 48V Brushless Servo Actuator'),
      ('FG-2000', 'Primary BOM for Smart Telemetry Gateway Controller Gen 2'),
      ('FG-3000', 'Primary BOM for 240W DIN Rail Power Supply'),
      ('SA-1100', 'Subassembly BOM for Pre-Wound Stator Coil'),
      ('SA-1200', 'Subassembly BOM for CNC Rotor Shaft & Bearing Hub'),
      ('SA-2100', 'Subassembly BOM for Populated Main Control PCB'),
      ('SA-3100', 'Subassembly BOM for Transformer & Heatsink Module')
    ON CONFLICT (product_number) DO NOTHING;


-- ==========================================
-- 4. SEED BILL OF MATERIALS ITEMS (LINES)
-- ==========================================
INSERT INTO bill_of_materials_item (
    parent_item_number,
    child_item_number,
    quantity
) VALUES
      -- FG-1000 (Servo Actuator) BOM lines
      ('FG-1000', 'SA-1100', 1.0000),
      ('FG-1000', 'SA-1200', 1.0000),
      ('FG-1000', 'PKG-902', 1.0000),
      ('FG-1000', 'PKG-903', 4.0000),

      -- SA-1100 (Stator Coil Subassembly) BOM lines
      ('SA-1100', 'RM-0101', 45.5000),
      ('SA-1100', 'RM-0103', 6.0000),

      -- SA-1200 (Rotor Shaft Subassembly) BOM lines
      ('SA-1200', 'RM-0102', 0.7500),
      ('SA-1200', 'RM-0104', 2.0000),

      -- FG-2000 (Telemetry Gateway) BOM lines
      ('FG-2000', 'SA-2100', 1.0000),
      ('FG-2000', 'PKG-901', 1.0000),
      ('FG-2000', 'PKG-902', 1.0000),

      -- SA-2100 (Main Control PCB Subassembly) BOM lines
      ('SA-2100', 'RM-0201', 1.0000),
      ('SA-2100', 'RM-0202', 1.0000),
      ('SA-2100', 'RM-0203', 28.0000),

      -- FG-3000 (DIN Rail Power Supply) BOM lines
      ('FG-3000', 'SA-3100', 1.0000),
      ('FG-3000', 'PKG-902', 1.0000),
      ('FG-3000', 'PKG-903', 2.0000),

      -- SA-3100 (Transformer & Heatsink Subassembly) BOM lines
      ('SA-3100', 'RM-0301', 1.0000),
      ('SA-3100', 'RM-0102', 0.4000)
    ON CONFLICT (parent_item_number, child_item_number) DO NOTHING;