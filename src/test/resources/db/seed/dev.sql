-- =====================================================================
-- seed/dev.sql  –  data for qa_dev
-- Same products as test + one inactive product (to test the is_active filter).
-- Run after schema.sql with qa_dev selected. Safe to re-run.
-- =====================================================================
-- Workbench 'safe updates' blocks DELETE without a key in WHERE; switch it off for this session
SET SQL_SAFE_UPDATES = 0;

DELETE FROM orders;
DELETE FROM customers;
DELETE FROM products;
ALTER TABLE orders    AUTO_INCREMENT = 1;
ALTER TABLE customers AUTO_INCREMENT = 1;
ALTER TABLE products  AUTO_INCREMENT = 1;

-- Inserts in one transaction (ALTER TABLE above auto-commits, so it stays outside)
START TRANSACTION;

INSERT INTO products (product_name, price, is_active) VALUES
                                                          ('Sauce Labs Backpack',               29.99, TRUE),
                                                          ('Sauce Labs Bike Light',              9.99, TRUE),
                                                          ('Sauce Labs Bolt T-Shirt',           15.99, TRUE),
                                                          ('Sauce Labs Fleece Jacket',          49.99, TRUE),
                                                          ('Sauce Labs Onesie',                  7.99, TRUE),
                                                          ('Test.allTheThings() T-Shirt (Red)', 15.99, TRUE),
                                                          ('Sauce Labs Coffee Mug',             12.99, FALSE);

INSERT INTO customers (first_name, last_name, postal_code, email) VALUES
                                                                      ('Dev',   'User',   '400001', 'dev.user@dev.local'),
                                                                      ('Kiran', 'Shah',   '380001', 'kiran.shah@dev.local');

INSERT INTO orders (customer_id, product_id, quantity, order_status) VALUES
    (1, 2, 3, 'PLACED');

COMMIT;