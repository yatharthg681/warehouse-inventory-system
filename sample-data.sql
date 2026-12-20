-- ============================================================================
-- Warehouse Inventory and Stock Movement System
-- Realistic Sample Data Script (MySQL 8 / InnoDB)
-- Target Database: warehouse_db (execute database/schema.sql first)
-- ============================================================================

USE warehouse_db;

START TRANSACTION;

-- ----------------------------------------------------------------------------
-- 1. MASTER DATA: ITEMS (5 records)
--    Includes varied categories, units, and reorder levels.
--    ITM-003 and ITM-005 will end up below their reorder levels to demonstrate
--    the low-stock alert functionality.
-- ----------------------------------------------------------------------------
INSERT INTO items (item_code, item_name, category, unit, reorder_level, unit_price, description, active) VALUES
('ITM-001', 'Industrial Barcode Scanner', 'Warehouse Equipment', 'PCS', 15, 4800.00, '2D wireless handheld barcode scanner for warehouse operations', TRUE),
('ITM-002', 'Thermal Shipping Label Printer', 'Warehouse Equipment', 'PCS', 10, 12500.00, 'High-speed 4x6 thermal shipping label printer', TRUE),
('ITM-003', 'Heavy-Duty Stretch Pallet Wrap', 'Packaging', 'ROLL', 25, 650.00, '500mm x 300m industrial pallet stretch film roll', TRUE),
('ITM-004', 'Steel Storage Shelving Unit', 'Storage', 'UNIT', 8, 8500.00, '5-tier heavy-duty galvanized steel warehouse rack', TRUE),
('ITM-005', 'Corrugated Shipping Cartons (L)', 'Packaging', 'BOX', 50, 120.00, 'Double-wall corrugated shipping boxes 60x40x40cm', TRUE);

-- ----------------------------------------------------------------------------
-- 2. MASTER DATA: WAREHOUSES (3 records)
--    Main Hub, North Depot, South Depot
-- ----------------------------------------------------------------------------
INSERT INTO warehouses (warehouse_code, warehouse_name, location, manager_name, contact_phone, active) VALUES
('WH-MAIN', 'Main Hub', 'Mumbai, Maharashtra', 'Rajesh Sharma', '+91-9820011223', TRUE),
('WH-NORTH', 'North Depot', 'Delhi, NCR', 'Ananya Verma', '+91-9811022334', TRUE),
('WH-SOUTH', 'South Depot', 'Bengaluru, Karnataka', 'Karthik Nair', '+91-9845033445', TRUE);

-- ----------------------------------------------------------------------------
-- 3. TRANSACTION DATA: STOCK RECEIPTS (5 records)
--    Inbound stock from suppliers into warehouses.
--    All item_id (1..5) and warehouse_id (1..3) reference master records above.
-- ----------------------------------------------------------------------------
INSERT INTO stock_receipts (receipt_number, item_id, warehouse_id, quantity, receipt_date, supplier_name, remarks) VALUES
('REC-2026-001', 1, 1, 60, DATE_SUB(CURDATE(), INTERVAL 15 DAY), 'Zebra Technologies India', 'Initial batch of barcode scanners at Main Hub'),
('REC-2026-002', 2, 1, 25, DATE_SUB(CURDATE(), INTERVAL 12 DAY), 'Honeywell Automation', 'Thermal label printers received at Main Hub'),
('REC-2026-003', 3, 2, 40, DATE_SUB(CURDATE(), INTERVAL 10 DAY), 'PackWell Industries', 'Stretch pallet wrap rolls received at North Depot'),
('REC-2026-004', 4, 1, 20, DATE_SUB(CURDATE(), INTERVAL 8 DAY), 'Godrej Storage Solutions', 'Steel shelving units received at Main Hub'),
('REC-2026-005', 5, 3, 120, DATE_SUB(CURDATE(), INTERVAL 6 DAY), 'BoxCraft Packaging', 'Corrugated shipping cartons received at South Depot');

-- ----------------------------------------------------------------------------
-- 4. TRANSACTION DATA: STOCK ISSUES (3 records)
--    Outbound stock dispatches. Quantities are strictly <= available stock.
--    ISS-2026-002 leaves ITM-003 at North Depot with 18 ROLL (reorder: 25 -> LOW_STOCK).
--    ISS-2026-003 leaves ITM-005 at South Depot with 35 BOX (reorder: 50 -> LOW_STOCK).
-- ----------------------------------------------------------------------------
INSERT INTO stock_issues (issue_number, item_id, warehouse_id, quantity, issue_date, issued_to, remarks) VALUES
('ISS-2026-001', 1, 1, 15, DATE_SUB(CURDATE(), INTERVAL 5 DAY), 'Main Hub Inbound Dock', 'Issued scanners to receiving dock team (Main Hub balance: 45)'),
('ISS-2026-002', 3, 2, 22, DATE_SUB(CURDATE(), INTERVAL 4 DAY), 'North Dispatch Line', 'Consumed pallet wrap for regional dispatches (North Depot balance: 18 <= 25 LOW_STOCK)'),
('ISS-2026-003', 5, 3, 85, DATE_SUB(CURDATE(), INTERVAL 3 DAY), 'South E-Commerce Fulfillment', 'Bulk carton issue for outbound orders (South Depot balance: 35 <= 50 LOW_STOCK)');

-- ----------------------------------------------------------------------------
-- 5. TRANSACTION DATA: STOCK TRANSFERS (2 records)
--    - TRF-2026-001 (COMPLETED): Moves 20 scanners from Main Hub (1) to North Depot (2).
--      Main Hub balance becomes 45 - 20 = 25; North Depot balance becomes 0 + 20 = 20.
--    - TRF-2026-002 (PENDING): Scheduled transfer of 8 printers from Main Hub (1) to South Depot (3).
--      PENDING transfers do NOT alter stock balances until marked COMPLETED.
-- ----------------------------------------------------------------------------
INSERT INTO stock_transfers (transfer_number, item_id, source_warehouse_id, destination_warehouse_id, transfer_date, quantity, status, remarks) VALUES
('TRF-2026-001', 1, 1, 2, DATE_SUB(CURDATE(), INTERVAL 2 DAY), 20, 'COMPLETED', 'Rebalancing 20 barcode scanners from Main Hub to North Depot'),
('TRF-2026-002', 2, 1, 3, DATE_SUB(CURDATE(), INTERVAL 1 DAY), 8, 'PENDING', 'Scheduled transfer of thermal printers from Main Hub to South Depot - awaiting dispatch');

COMMIT;
