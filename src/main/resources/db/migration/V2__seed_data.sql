-- Demo data. All demo users share the password: Password@123

INSERT INTO roles (name) VALUES ('ADMIN'), ('MANAGER'), ('STAFF');

INSERT INTO users (username, password_hash, full_name) VALUES
 ('admin',   '$2y$10$0fk.RDM6LgJ8jYhx0Ghn3.s7kEtauAtlJE2QCwXDtLSEh2HiRh3sa', 'Asha Admin'),
 ('manager', '$2y$10$EmQ5v9ArrAD7oBIFA2cMwOIPopkWoaiBu1YqtPzuBdRdXswn5WXVS', 'Manoj Manager'),
 ('staff',   '$2y$10$oCyIOHLWFcxomNDy2P45EeRjGpzg9y5k/2D12l62XoeC3bWOXTw0a', 'Sneha Staff'),
 ('priya',   '$2y$10$WWEAKASyXDPDUdTGHvbx3u4mu0jFp30E3ZFKTjc58q4upbNkWUXUe', 'Priya Staff');

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u JOIN roles r ON
   (u.username = 'admin'   AND r.name = 'ADMIN')
OR (u.username = 'manager' AND r.name = 'MANAGER')
OR (u.username IN ('staff', 'priya') AND r.name = 'STAFF');

INSERT INTO suppliers (name, email, phone) VALUES
 ('Sharma Stationers',     'orders@sharmastationers.example', '9811100001'),
 ('Bright Electronics',    'sales@brightelectronics.example', '9811100002'),
 ('CleanPro Supplies',     'hello@cleanpro.example',          '9811100003'),
 ('Fresh Pantry Traders',  'desk@freshpantry.example',        '9811100004'),
 ('OfficeMart Furniture',  'care@officemart.example',         '9811100005');

INSERT INTO products (sku, name, category, price, stock, reorder_level, supplier_id)
SELECT p.sku, p.name, p.category, p.price, p.stock, p.reorder, s.id
FROM (VALUES
 (1, 'STN-001', 'A4 Copier Paper (500 sheets)', 'STATIONERY',  289.00, 120, 40, 'Sharma Stationers'),
 (2, 'STN-002', 'Blue Ball Pen (box of 50)',    'STATIONERY',  250.00,  18, 20, 'Sharma Stationers'),
 (3, 'STN-003', 'Spiral Notebook A5',           'STATIONERY',   45.00, 200, 60, 'Sharma Stationers'),
 (4, 'STN-004', 'Permanent Marker (pack of 10)','STATIONERY',  180.00,   9, 15, 'Sharma Stationers'),
 (5, 'STN-005', 'Stapler Pins (box)',           'STATIONERY',   35.00,  75, 25, 'Sharma Stationers'),
 (6, 'ELC-001', 'Wireless Mouse',               'ELECTRONICS', 599.00,  32, 10, 'Bright Electronics'),
 (7, 'ELC-002', 'USB-C Charging Cable 1m',      'ELECTRONICS', 249.00,   6, 15, 'Bright Electronics'),
 (8, 'ELC-003', 'HDMI Cable 2m',                'ELECTRONICS', 329.00,  22, 8,  'Bright Electronics'),
 (9, 'ELC-004', 'Laptop Stand (aluminium)',     'ELECTRONICS',1299.00,  14, 5,  'Bright Electronics'),
 (10, 'ELC-005', 'Extension Board 6 socket',     'ELECTRONICS', 699.00,   4, 6,  'Bright Electronics'),
 (11, 'CLN-001', 'Floor Cleaner 5L',             'CLEANING',    420.00,  26, 10, 'CleanPro Supplies'),
 (12, 'CLN-002', 'Hand Wash Refill 1L',          'CLEANING',    150.00,  40, 20, 'CleanPro Supplies'),
 (13, 'CLN-003', 'Sanitiser 500ml',              'CLEANING',    125.00,   8, 25, 'CleanPro Supplies'),
 (14, 'CLN-004', 'Garbage Bags (pack of 30)',    'CLEANING',     99.00,  55, 20, 'CleanPro Supplies'),
 (15, 'CLN-005', 'Microfibre Cloth (pack of 5)', 'CLEANING',    160.00,  31, 12, 'CleanPro Supplies'),
 (16, 'PNT-001', 'Tea Powder 1kg',               'PANTRY',      380.00,  12, 10, 'Fresh Pantry Traders'),
 (17, 'PNT-002', 'Sugar 5kg',                    'PANTRY',      240.00,  20, 8,  'Fresh Pantry Traders'),
 (18, 'PNT-003', 'Instant Coffee 200g',          'PANTRY',      410.00,   5, 8,  'Fresh Pantry Traders'),
 (19, 'PNT-004', 'Paper Cups (pack of 100)',     'PANTRY',       85.00,  90, 30, 'Fresh Pantry Traders'),
 (20, 'PNT-005', 'Drinking Water Can 20L',       'PANTRY',       70.00,  16, 12, 'Fresh Pantry Traders'),
 (21, 'FUR-001', 'Ergonomic Office Chair',       'FURNITURE',  5999.00,   7, 3,  'OfficeMart Furniture'),
 (22, 'FUR-002', 'Standing Desk',                'FURNITURE', 12999.00,   2, 2,  'OfficeMart Furniture'),
 (23, 'FUR-003', 'Filing Cabinet 3 drawer',      'FURNITURE',  4499.00,   3, 3,  'OfficeMart Furniture'),
 (24, 'FUR-004', 'Whiteboard 4x3 ft',            'FURNITURE',  1899.00,  10, 4,  'OfficeMart Furniture')
) AS p(ord, sku, name, category, price, stock, reorder, supplier)
JOIN suppliers s ON s.name = p.supplier
ORDER BY p.ord;

-- Opening stock movement for every product
INSERT INTO stock_movements (product_id, type, quantity_change, balance_after, note, created_by)
SELECT id, 'RECEIPT', stock, stock, 'Opening stock', 'system' FROM products WHERE stock > 0 ORDER BY id;

-- Sample purchase requests in every status
INSERT INTO purchase_requests (product_id, quantity, status, reason, requested_by, decided_by, decision_note, created_at, decided_at, received_at)
SELECT p.id, 30, 'PENDING', 'Pens are almost finished for the exam week', u.id, NULL, NULL, now() - interval '1 day', NULL, NULL
FROM products p, users u WHERE p.sku = 'STN-002' AND u.username = 'staff';

INSERT INTO purchase_requests (product_id, quantity, status, reason, requested_by, decided_by, decision_note, created_at, decided_at, received_at)
SELECT p.id, 50, 'PENDING', 'Sanitiser stock is low before the open day', u.id, NULL, NULL, now() - interval '3 hours', NULL, NULL
FROM products p, users u WHERE p.sku = 'CLN-003' AND u.username = 'priya';

INSERT INTO purchase_requests (product_id, quantity, status, reason, requested_by, decided_by, decision_note, created_at, decided_at, received_at)
SELECT p.id, 20, 'APPROVED', 'Charging cables keep going missing from the lab', u.id, m.id, 'Approved. Order today.', now() - interval '2 days', now() - interval '1 day', NULL
FROM products p, users u, users m WHERE p.sku = 'ELC-002' AND u.username = 'priya' AND m.username = 'manager';

INSERT INTO purchase_requests (product_id, quantity, status, reason, requested_by, decided_by, decision_note, created_at, decided_at, received_at)
SELECT p.id, 15, 'REJECTED', 'Need a second standing desk', u.id, m.id, 'No budget this quarter. Raise again next month.', now() - interval '4 days', now() - interval '3 days', NULL
FROM products p, users u, users m WHERE p.sku = 'FUR-002' AND u.username = 'staff' AND m.username = 'manager';

INSERT INTO purchase_requests (product_id, quantity, status, reason, requested_by, decided_by, decision_note, created_at, decided_at, received_at)
SELECT p.id, 10, 'CANCELLED', 'Raised by mistake', u.id, NULL, NULL, now() - interval '5 days', NULL, NULL
FROM products p, users u WHERE p.sku = 'PNT-005' AND u.username = 'staff';

-- One request already received: stock and movement updated together
INSERT INTO purchase_requests (product_id, quantity, status, reason, requested_by, decided_by, decision_note, created_at, decided_at, received_at)
SELECT p.id, 60, 'RECEIVED', 'Restock copier paper for the print room', u.id, m.id, 'Approved', now() - interval '8 days', now() - interval '7 days', now() - interval '6 days'
FROM products p, users u, users m WHERE p.sku = 'STN-001' AND u.username = 'staff' AND m.username = 'manager';

UPDATE products SET stock = stock + 60 WHERE sku = 'STN-001';

INSERT INTO stock_movements (product_id, type, quantity_change, balance_after, note, reference_request_id, created_by, created_at)
SELECT p.id, 'RECEIPT', 60, p.stock, 'Goods received for request', r.id, 'manager', now() - interval '6 days'
FROM products p JOIN purchase_requests r ON r.product_id = p.id AND r.status = 'RECEIVED' WHERE p.sku = 'STN-001';
