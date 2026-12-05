-- =====================================================================
-- seed/test.sql  –  data for qa_test (the default environment)
-- Run after schema.sql with qa_test selected. Safe to re-run.
-- =====================================================================
-- Workbench 'safe updates' blocks DELETE without a key in WHERE; switch it off for this session
SET SQL_SAFE_UPDATES = 0;

-- Clear child before parent, then reset ids so they start from 1 again
DELETE FROM orders;
DELETE FROM customers;
DELETE FROM products;
ALTER TABLE orders    AUTO_INCREMENT = 1;
ALTER TABLE customers AUTO_INCREMENT = 1;
ALTER TABLE products  AUTO_INCREMENT = 1;

-- Inserts in one transaction (ALTER TABLE above auto-commits, so it stays outside)
START TRANSACTION;

-- The 6 SauceDemo products with their UI prices
INSERT INTO products (product_name, price, is_active) VALUES
                                                          ('Sauce Labs Backpack',               29.99, TRUE),
                                                          ('Sauce Labs Bike Light',              9.99, TRUE),
                                                          ('Sauce Labs Bolt T-Shirt',           15.99, TRUE),
                                                          ('Sauce Labs Fleece Jacket',          49.99, TRUE),
                                                          ('Sauce Labs Onesie',                  7.99, TRUE),
                                                          ('Test.allTheThings() T-Shirt (Red)', 15.99, TRUE);

INSERT INTO customers (first_name, last_name, postal_code, email) VALUES
                                                                      ('Asha',  'Rao',    '560001', 'asha.rao@test.local'),
                                                                      ('Ravi',  'Kumar',  '110001', 'ravi.kumar@test.local'),
                                                                      ('Meera', 'Nair',   '682001', 'meera.nair@test.local');

INSERT INTO orders (customer_id, product_id, quantity, order_status) VALUES
                                                                         (1, 1, 1, 'PLACED'),
                                                                         (2, 4, 2, 'SHIPPED');

COMMIT;