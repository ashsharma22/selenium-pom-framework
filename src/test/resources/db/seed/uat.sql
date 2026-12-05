-- =====================================================================
-- seed/uat.sql  –  data for qa_uat (read-only for qa_user)
-- Curated "business" data. Run as root after schema.sql with qa_uat selected.
-- =====================================================================
-- Workbench 'safe updates' blocks DELETE without a key in WHERE; switch it off for this session
use qa_uat;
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
                                                          ('Test.allTheThings() T-Shirt (Red)', 15.99, TRUE);

INSERT INTO customers (first_name, last_name, postal_code, email) VALUES
                                                                      ('Uat',    'Signoff', '600001', 'uat.signoff@uat.local'),
                                                                      ('Priya',  'Menon',   '500001', 'priya.menon@uat.local');

INSERT INTO orders (customer_id, product_id, quantity, order_status) VALUES
    (1, 1, 1, 'SHIPPED');

COMMIT;