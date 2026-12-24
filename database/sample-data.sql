USE warehouse_db;

-- =============================================================================
-- Sample Data for Warehouse Inventory & Stock Movement Management System
-- =============================================================================
-- Run against a freshly created or cleared warehouse_db (after schema.sql)
-- to avoid duplicate code errors.

-- Optional reset (uncomment only if clearing existing rows first):
-- SET SQL_SAFE_UPDATES = 0;
-- DELETE FROM stock_transfer;
-- DELETE FROM stock_issue;
-- DELETE FROM stock_receipt;
-- DELETE FROM item;
-- DELETE FROM warehouse;
-- SET SQL_SAFE_UPDATES = 1;

-- 1. Items (7 active, 1 inactive with no movements)
INSERT INTO item (item_code, item_name, category, unit, reorder_level, active) VALUES
('ITM-101', 'Hex Steel Bolt M10',       'Fasteners',  'Pieces',  100.00, TRUE),
('ITM-102', 'Copper Wiring 2.5mm',      'Electrical', 'Meters',  150.00, TRUE),
('ITM-103', 'Heavy Duty Bearing 6204',  'Mechanical', 'Units',    40.00, TRUE),
('ITM-104', 'Industrial Safety Helmet', 'Safety',     'Units',    30.00, TRUE),
('ITM-105', 'PVC Conduit Pipe 25mm',    'Plumbing',   'Lengths',  80.00, TRUE),
('ITM-106', 'Hydraulic Oil ISO 46',     'Lubricants', 'Liters',   60.00, TRUE),
('ITM-107', 'Corrugated Packing Box L', 'Packaging',  'Boxes',   120.00, TRUE),
('ITM-108', 'Halogen Work Lamp 500W',   'Electrical', 'Units',    20.00, FALSE);

-- 2. Warehouses (3 active, 1 inactive with no movements)
INSERT INTO warehouse (warehouse_code, warehouse_name, address, city, contact_person, active) VALUES
('WH-CHN', 'Chennai Central Hub',     'Plot 42, Guindy Industrial Estate', 'Chennai',   'Arjun Nair',     TRUE),
('WH-BLR', 'Bengaluru South Depot',   '18 Peenya Phase II, Tumkur Road',   'Bengaluru', 'Meera Kulkarni', TRUE),
('WH-PUN', 'Pune West Facility',      'Sector 7, Chakan MIDC',             'Pune',      'Rohan Deshmukh', TRUE),
('WH-HYD', 'Hyderabad Transit Store', 'Survey 114, Balanagar',             'Hyderabad', 'Kavitha Reddy',  FALSE);

-- 3. Stock Receipts (21 receipts)
INSERT INTO stock_receipt (receipt_number, item_id, warehouse_id, receipt_date, quantity, reference_number, remarks) VALUES
('RCP-2026-001', (SELECT item_id FROM item WHERE item_code = 'ITM-101'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-CHN'), '2026-12-02', 250.00, 'PO-2026-401', 'Opening batch from Bharat Fasteners'),
('RCP-2026-002', (SELECT item_id FROM item WHERE item_code = 'ITM-101'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-BLR'), '2026-12-03', 180.00, 'PO-2026-402', 'Quarterly fastener restock'),
('RCP-2026-003', (SELECT item_id FROM item WHERE item_code = 'ITM-101'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-PUN'), '2026-12-04', 120.00, 'PO-2026-403', 'Initial stock allocation'),

('RCP-2026-004', (SELECT item_id FROM item WHERE item_code = 'ITM-102'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-CHN'), '2026-12-03', 320.00, 'PO-2026-404', 'Bulk drum delivery'),
('RCP-2026-005', (SELECT item_id FROM item WHERE item_code = 'ITM-102'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-BLR'), '2026-12-04', 260.00, 'PO-2026-405', 'Electrical bay replenishment'),
('RCP-2026-006', (SELECT item_id FROM item WHERE item_code = 'ITM-102'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-PUN'), '2026-12-05',  50.00, 'PO-2026-406', 'Partial shipment; awaiting transfer'),

('RCP-2026-007', (SELECT item_id FROM item WHERE item_code = 'ITM-103'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-CHN'), '2026-12-04',  95.00, 'PO-2026-407', 'OEM bearing crates'),
('RCP-2026-008', (SELECT item_id FROM item WHERE item_code = 'ITM-103'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-BLR'), '2026-12-05',  80.00, 'PO-2026-408', 'Standard reserve stock'),
('RCP-2026-009', (SELECT item_id FROM item WHERE item_code = 'ITM-103'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-PUN'), '2026-12-06',  55.00, 'PO-2026-409', 'Maintenance line stock'),

('RCP-2026-010', (SELECT item_id FROM item WHERE item_code = 'ITM-104'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-CHN'), '2026-12-05',  60.00, 'PO-2026-410', 'PPE compliance lot'),
('RCP-2026-011', (SELECT item_id FROM item WHERE item_code = 'ITM-104'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-BLR'), '2026-12-06',  50.00, 'PO-2026-411', 'Floor safety reserve'),
('RCP-2026-012', (SELECT item_id FROM item WHERE item_code = 'ITM-104'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-PUN'), '2026-12-07',  25.00, 'PO-2026-412', 'Low opening lot — reorder queued'),

('RCP-2026-013', (SELECT item_id FROM item WHERE item_code = 'ITM-105'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-CHN'), '2026-12-06', 200.00, 'PO-2026-413', 'Conduit bundle delivery'),
('RCP-2026-014', (SELECT item_id FROM item WHERE item_code = 'ITM-105'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-BLR'), '2026-12-07', 150.00, 'PO-2026-414', 'Plumbing section restock'),
('RCP-2026-015', (SELECT item_id FROM item WHERE item_code = 'ITM-105'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-PUN'), '2026-12-08', 140.00, 'PO-2026-415', 'Bulk site supply'),

('RCP-2026-016', (SELECT item_id FROM item WHERE item_code = 'ITM-106'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-CHN'), '2026-12-07', 120.00, 'PO-2026-416', 'Sealed 20L drums (x6)'),
('RCP-2026-017', (SELECT item_id FROM item WHERE item_code = 'ITM-106'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-BLR'), '2026-12-08', 140.00, 'PO-2026-417', 'Sealed 20L drums (x7)'),
('RCP-2026-018', (SELECT item_id FROM item WHERE item_code = 'ITM-106'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-PUN'), '2026-12-09', 100.00, 'PO-2026-418', 'Sealed 20L drums (x5)'),

('RCP-2026-019', (SELECT item_id FROM item WHERE item_code = 'ITM-107'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-CHN'), '2026-12-09', 400.00, 'PO-2026-419', 'Flat-packed pallets'),
('RCP-2026-020', (SELECT item_id FROM item WHERE item_code = 'ITM-107'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-BLR'), '2026-12-10',  95.00, 'PO-2026-420', 'Express packaging replenishment'),
('RCP-2026-021', (SELECT item_id FROM item WHERE item_code = 'ITM-107'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-PUN'), '2026-12-11', 220.00, 'PO-2026-421', 'Standard dispatch stock');

-- 4. Stock Issues (9 issues)
INSERT INTO stock_issue (issue_number, item_id, warehouse_id, issue_date, quantity, issued_to, purpose) VALUES
('ISS-2026-001', (SELECT item_id FROM item WHERE item_code = 'ITM-101'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-CHN'), '2026-12-10',  60.00, 'Assembly Line A',      'Frame mounting work order'),
('ISS-2026-002', (SELECT item_id FROM item WHERE item_code = 'ITM-101'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-BLR'), '2026-12-14', 110.00, 'Maintenance Team',     'Rack reinforcement project'),
('ISS-2026-003', (SELECT item_id FROM item WHERE item_code = 'ITM-102'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-CHN'), '2026-12-12',  90.00, 'Site Electrical Crew', 'Panel wiring upgrade'),
('ISS-2026-004', (SELECT item_id FROM item WHERE item_code = 'ITM-103'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-CHN'), '2026-12-16',  20.00, 'Conveyor Retrofit',    'Scheduled roller replacement'),
('ISS-2026-005', (SELECT item_id FROM item WHERE item_code = 'ITM-103'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-PUN'), '2026-12-19',  35.00, 'CNC Spindle Repair',   'Urgent breakdown maintenance'),
('ISS-2026-006', (SELECT item_id FROM item WHERE item_code = 'ITM-104'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-CHN'), '2026-12-13',  12.00, 'New Hire Onboarding',  'Issued to December batch'),
('ISS-2026-007', (SELECT item_id FROM item WHERE item_code = 'ITM-105'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-BLR'), '2026-12-18',  40.00, 'Plant Expansion',      'Bay C cable routing'),
('ISS-2026-008', (SELECT item_id FROM item WHERE item_code = 'ITM-106'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-CHN'), '2026-12-20',  85.00, 'Press Maintenance',    'Hydraulic oil flush and refill'),
('ISS-2026-009', (SELECT item_id FROM item WHERE item_code = 'ITM-107'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-CHN'), '2026-12-22', 150.00, 'Dispatch Bay 2',       'End-of-month outbound orders');

-- 5. Stock Transfers (3 COMPLETED, 2 PENDING, 1 CANCELLED)
INSERT INTO stock_transfer (transfer_number, item_id, from_warehouse_id, to_warehouse_id, transfer_date, quantity, status) VALUES
('TRF-2026-001', (SELECT item_id FROM item WHERE item_code = 'ITM-101'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-CHN'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-PUN'), '2026-12-15', 40.00, 'COMPLETED'),
('TRF-2026-002', (SELECT item_id FROM item WHERE item_code = 'ITM-102'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-BLR'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-PUN'), '2026-12-17', 60.00, 'COMPLETED'),
('TRF-2026-003', (SELECT item_id FROM item WHERE item_code = 'ITM-105'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-PUN'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-CHN'), '2026-12-20', 30.00, 'COMPLETED'),
('TRF-2026-004', (SELECT item_id FROM item WHERE item_code = 'ITM-101'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-CHN'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-BLR'), '2026-12-22', 30.00, 'PENDING'),
('TRF-2026-005', (SELECT item_id FROM item WHERE item_code = 'ITM-103'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-BLR'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-PUN'), '2026-12-23', 25.00, 'PENDING'),
('TRF-2026-006', (SELECT item_id FROM item WHERE item_code = 'ITM-105'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-CHN'), (SELECT warehouse_id FROM warehouse WHERE warehouse_code = 'WH-BLR'), '2026-12-21', 50.00, 'CANCELLED');