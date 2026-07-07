-- ============================================================
-- Zepto quick-commerce — demo seed data
-- Run with: docker compose exec postgres psql -U postgres -d zepto -f /seed.sql
-- ============================================================

-- ---------- Dark stores (spread across Delhi/NCR) ----------
INSERT INTO dark_stores (id, name, x, y, replenish_strategy_type) VALUES
(1, 'Zepto Connaught Place',   77.2090, 28.6139, 'THRESHOLD'),
(2, 'Zepto Karol Bagh',        77.1900, 28.6519, 'WEEKLY'),
(3, 'Zepto Rajouri Garden',    77.1200, 28.6465, 'THRESHOLD'),
(4, 'Zepto Saket',             77.2100, 28.5245, 'THRESHOLD'),
(5, 'Zepto Dwarka',            77.0460, 28.5921, 'WEEKLY'),
(6, 'Zepto Noida Sector 18',   77.3260, 28.5700, 'THRESHOLD')
ON CONFLICT (id) DO NOTHING;

SELECT setval('dark_stores_id_seq', (SELECT MAX(id) FROM dark_stores));

-- ---------- Products (sku is the primary key, chosen as readable ids) ----------
INSERT INTO products (sku, name, price, category, image_url) VALUES
-- Dairy
(101, 'Amul Milk 500ml',            32.00, 'dairy',      NULL),
(102, 'Amul Butter 100g',           54.00, 'dairy',      NULL),
(103, 'Mother Dairy Curd 400g',     40.00, 'dairy',      NULL),
(104, 'Amul Cheese Slices 200g',    120.00,'dairy',      NULL),
(105, 'Paneer 200g',                80.00, 'dairy',      NULL),
-- Bakery
(110, 'Whole Wheat Bread 400g',     45.00, 'bakery',     NULL),
(111, 'Brown Bread 400g',           48.00, 'bakery',     NULL),
(112, 'Burger Buns (Pack of 4)',    55.00, 'bakery',     NULL),
(113, 'Croissant (Pack of 2)',      70.00, 'bakery',     NULL),
-- Produce
(120, 'Onion 1kg',                  35.00, 'produce',    NULL),
(121, 'Potato 1kg',                 28.00, 'produce',    NULL),
(122, 'Tomato 1kg',                 40.00, 'produce',    NULL),
(123, 'Apple 1kg',                  180.00,'produce',    NULL),
(124, 'Banana (Dozen)',             60.00, 'produce',    NULL),
(125, 'Spinach Bunch',              25.00, 'produce',    NULL),
-- Eggs & Meat
(130, 'Eggs Tray of 6',             54.00, 'eggs_meat',  NULL),
(131, 'Eggs Tray of 12',            99.00, 'eggs_meat',  NULL),
(132, 'Chicken Breast 500g',        220.00,'eggs_meat',  NULL),
-- Snacks
(140, 'Lays Classic 52g',           20.00, 'snacks',     NULL),
(141, 'Kurkure Masala Munch 90g',   20.00, 'snacks',     NULL),
(142, 'Oreo Biscuits 120g',         30.00, 'snacks',     NULL),
(143, 'Parle-G 200g',               25.00, 'snacks',     NULL),
(144, 'Haldiram Bhujia 200g',       55.00, 'snacks',     NULL),
(145, 'Mixed Nuts 250g',            250.00,'snacks',     NULL),
-- Beverages
(150, 'Coca-Cola 750ml',            40.00, 'beverages',  NULL),
(151, 'Sprite 750ml',               40.00, 'beverages',  NULL),
(152, 'Real Orange Juice 1L',       110.00,'beverages',  NULL),
(153, 'Tata Tea Gold 250g',         140.00,'beverages',  NULL),
(154, 'Nescafe Classic 50g',        180.00,'beverages',  NULL),
(155, 'Bisleri Water 1L',           20.00, 'beverages',  NULL),
-- Household
(160, 'Surf Excel 1kg',             210.00,'household',  NULL),
(161, 'Vim Dishwash Bar (Pack 3)',  45.00, 'household',  NULL),
(162, 'Harpic Toilet Cleaner 500ml',95.00, 'household',  NULL),
(163, 'Garbage Bags (Pack of 30)',  99.00, 'household',  NULL),
(164, 'Good Knight Refill',         75.00, 'household',  NULL),
-- Personal care
(170, 'Colgate Toothpaste 150g',    85.00, 'personal_care', NULL),
(171, 'Dove Soap (Pack of 3)',      150.00,'personal_care', NULL),
(172, 'Head & Shoulders 340ml',     240.00,'personal_care', NULL),
(173, 'Nivea Body Lotion 200ml',    195.00,'personal_care', NULL),
(174, 'Gillette Razor',             99.00, 'personal_care', NULL),
-- Baby care
(180, 'Pampers Diapers (Pack of 20)', 399.00, 'baby_care', NULL),
(181, 'Cerelac Baby Food 300g',      210.00, 'baby_care', NULL),
-- Pet care
(190, 'Pedigree Dog Food 1kg',      280.00, 'pet_care', NULL),
(191, 'Whiskas Cat Food 480g',      210.00, 'pet_care', NULL)
ON CONFLICT (sku) DO NOTHING;

-- ---------- Inventory: stock every product at every store, with varied levels ----------
-- (a couple of rows deliberately near/at the reorder threshold to demonstrate
--  ThresholdReplenishStrategy firing when you place an order against them)
INSERT INTO inventory (dark_store_id, sku, quantity, reorder_threshold, version)
SELECT ds.id, p.sku,
       -- pseudo-random-ish but deterministic quantity spread between 5 and 120
       10 + ((ds.id * 17 + p.sku) % 110) AS quantity,
       10 AS reorder_threshold,
       0 AS version
FROM dark_stores ds
CROSS JOIN products p
ON CONFLICT (dark_store_id, sku) DO NOTHING;

-- A few intentionally LOW-stock rows at store 1, so placing even a small
-- order there crosses the reorder threshold and you can watch
-- ReplenishEventConsumer + ThresholdReplenishStrategy fire in the logs.
UPDATE inventory SET quantity = 11 WHERE dark_store_id = 1 AND sku IN (101, 110, 140);
UPDATE inventory SET quantity = 3  WHERE dark_store_id = 1 AND sku = 123; -- apples almost out

-- ---------- Expanded app-like catalog with photos ----------
INSERT INTO products (sku, name, price, category, image_url) VALUES
-- Breakfast & staples
(201, 'Quaker Oats 1kg',              195.00, 'breakfast', 'https://images.unsplash.com/photo-1517673132405-a56a62b18caf?auto=format&fit=crop&w=500&q=80'),
(202, 'Kellogg''s Corn Flakes 475g',  210.00, 'breakfast', 'https://images.unsplash.com/photo-1521483451569-e33803c0330c?auto=format&fit=crop&w=500&q=80'),
(203, 'Yoga Bar Muesli 700g',         349.00, 'breakfast', 'https://images.unsplash.com/photo-1517093157656-b9eccef91cb1?auto=format&fit=crop&w=500&q=80'),
(204, 'Aashirvaad Atta 5kg',          265.00, 'staples',   'https://images.unsplash.com/photo-1574323347407-f5e1ad6d020b?auto=format&fit=crop&w=500&q=80'),
(205, 'India Gate Basmati Rice 1kg',  165.00, 'staples',   'https://images.unsplash.com/photo-1536304993881-ff6e9eefa2a6?auto=format&fit=crop&w=500&q=80'),
(206, 'Fortune Sunflower Oil 1L',     145.00, 'staples',   'https://images.unsplash.com/photo-1474979266404-7eaacbcd87c5?auto=format&fit=crop&w=500&q=80'),
-- Fresh and frozen
(207, 'Tender Coconut',                65.00, 'produce',   'https://images.unsplash.com/photo-1553787434-45e1d4e4cb70?auto=format&fit=crop&w=500&q=80'),
(208, 'Avocado 2 pcs',                249.00, 'produce',   'https://images.unsplash.com/photo-1523049673857-eb18f1d7b578?auto=format&fit=crop&w=500&q=80'),
(209, 'Broccoli 250g',                 75.00, 'produce',   'https://images.unsplash.com/photo-1459411621453-7b03977f4bfc?auto=format&fit=crop&w=500&q=80'),
(210, 'McCain French Fries 420g',     125.00, 'frozen',    'https://images.unsplash.com/photo-1576107232684-1279f390859f?auto=format&fit=crop&w=500&q=80'),
(211, 'Frozen Green Peas 500g',        95.00, 'frozen',    'https://images.unsplash.com/photo-1564894809611-1742fc40ed80?auto=format&fit=crop&w=500&q=80'),
(212, 'Vanilla Ice Cream 700ml',      199.00, 'frozen',    'https://images.unsplash.com/photo-1567206563064-6f60f40a2b57?auto=format&fit=crop&w=500&q=80'),
-- Instant food and beverages
(213, 'Maggi Noodles Pack of 4',       56.00, 'instant_food', 'https://images.unsplash.com/photo-1569718212165-3a8278d5f624?auto=format&fit=crop&w=500&q=80'),
(214, 'MTR Poha Cup 80g',              45.00, 'instant_food', 'https://images.unsplash.com/photo-1604909052743-94e838986d24?auto=format&fit=crop&w=500&q=80'),
(215, 'Ready To Eat Dal Makhani',     115.00, 'instant_food', 'https://images.unsplash.com/photo-1546833999-b9f581a1996d?auto=format&fit=crop&w=500&q=80'),
(216, 'Paper Boat Aamras 1L',         120.00, 'beverages', 'https://images.unsplash.com/photo-1600271886742-f049cd451bba?auto=format&fit=crop&w=500&q=80'),
(217, 'Red Bull Energy Drink 250ml',  125.00, 'beverages', 'https://images.unsplash.com/photo-1622543925917-763c34d1a86e?auto=format&fit=crop&w=500&q=80'),
(218, 'Cold Coffee 200ml',             55.00, 'beverages', 'https://images.unsplash.com/photo-1461023058943-07fcbe16d735?auto=format&fit=crop&w=500&q=80'),
-- Home, care and premium snacks
(219, 'Dark Fantasy Choco Fills 300g', 120.00, 'snacks', 'https://images.unsplash.com/photo-1606313564200-e75d5e30476c?auto=format&fit=crop&w=500&q=80'),
(220, 'Protein Bar Pack of 6',         360.00, 'snacks', 'https://images.unsplash.com/photo-1622484211148-291e6b01c550?auto=format&fit=crop&w=500&q=80'),
(221, 'Doritos Nacho Cheese 150g',      95.00, 'snacks', 'https://images.unsplash.com/photo-1566478989037-eec170784d0b?auto=format&fit=crop&w=500&q=80'),
(222, 'Lizol Floor Cleaner 1L',        210.00, 'household', 'https://images.unsplash.com/photo-1585421514284-efb74c2b69ba?auto=format&fit=crop&w=500&q=80'),
(223, 'Dettol Handwash Refill 750ml',  109.00, 'personal_care', 'https://images.unsplash.com/photo-1584483720412-ce931f4aefa8?auto=format&fit=crop&w=500&q=80'),
(224, 'Himalaya Baby Wipes 72 pcs',     99.00, 'baby_care', 'https://images.unsplash.com/photo-1583947581924-860bda6a26df?auto=format&fit=crop&w=500&q=80')
ON CONFLICT (sku) DO UPDATE
SET name = EXCLUDED.name,
    price = EXCLUDED.price,
    category = EXCLUDED.category,
    image_url = EXCLUDED.image_url;

INSERT INTO inventory (dark_store_id, sku, quantity, reorder_threshold, version)
SELECT ds.id, p.sku,
       18 + ((ds.id * 23 + p.sku) % 95) AS quantity,
       12 AS reorder_threshold,
       0 AS version
FROM dark_stores ds
JOIN products p ON p.sku BETWEEN 201 AND 224
ON CONFLICT (dark_store_id, sku) DO UPDATE
SET quantity = EXCLUDED.quantity,
    reorder_threshold = EXCLUDED.reorder_threshold;

-- ---------- Users (various locations around Delhi/NCR) ----------
INSERT INTO users (id, name, x, y) VALUES
(1,  'Kaushal Sharma',   77.2090, 28.6139),
(2,  'Ananya Verma',     77.1900, 28.6519),
(3,  'Rohan Mehta',      77.1200, 28.6465),
(4,  'Priya Nair',       77.2100, 28.5245),
(5,  'Vikram Singh',     77.0460, 28.5921),
(6,  'Sneha Kapoor',     77.3260, 28.5700),
(7,  'Arjun Rao',        77.2000, 28.6100),
(8,  'Ishita Bose',      77.1950, 28.6400),
(9,  'Karan Malhotra',   77.1300, 28.6300),
(10, 'Divya Iyer',       77.2200, 28.5300)
ON CONFLICT (id) DO NOTHING;

SELECT setval('users_id_seq', (SELECT MAX(id) FROM users));

-- ---------- Delivery partners (spread across stores, mostly available) ----------
INSERT INTO delivery_partners (id, name, current_dark_store_id, status) VALUES
(1,  'Suresh Kumar',   1, 'AVAILABLE'),
(2,  'Ramesh Yadav',   1, 'AVAILABLE'),
(3,  'Amit Chauhan',   1, 'ON_DELIVERY'),
(4,  'Deepak Joshi',   2, 'AVAILABLE'),
(5,  'Manoj Tiwari',   2, 'AVAILABLE'),
(6,  'Sanjay Gupta',   3, 'AVAILABLE'),
(7,  'Rakesh Pandey',  3, 'OFFLINE'),
(8,  'Anil Kumar',     4, 'AVAILABLE'),
(9,  'Vinod Sharma',   5, 'AVAILABLE'),
(10, 'Sunil Yadav',    6, 'AVAILABLE')
ON CONFLICT (id) DO NOTHING;

SELECT setval('delivery_partners_id_seq', (SELECT MAX(id) FROM delivery_partners));

-- ---------- Sanity check ----------
SELECT 'dark_stores' AS table_name, count(*) FROM dark_stores
UNION ALL SELECT 'products', count(*) FROM products
UNION ALL SELECT 'inventory', count(*) FROM inventory
UNION ALL SELECT 'users', count(*) FROM users
UNION ALL SELECT 'delivery_partners', count(*) FROM delivery_partners;
