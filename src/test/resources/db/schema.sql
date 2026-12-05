-- =====================================================================
-- schema.sql
-- Creates the tables. Run as root once per schema (qa_dev, qa_test, qa_uat)
-- after selecting that schema as the default. Safe to re-run: it drops first.
-- ====================================================================
-- uncooment this if you are creating the data from the scratch for dev, qa or uat; USE qa_uat;
-- Drop child before parent, so foreign keys don't block the drop
DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS customers;
DROP TABLE IF EXISTS products;

-- Products shown on SauceDemo (source of truth for the UI price check)
CREATE TABLE products (
                          product_id   INT           NOT NULL AUTO_INCREMENT,
                          product_name VARCHAR(100)  NOT NULL,
                          price        DECIMAL(10,2) NOT NULL,
                          is_active    BOOLEAN       NOT NULL DEFAULT TRUE,
                          created_at   TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
                          PRIMARY KEY (product_id),
                          CONSTRAINT uk_products_name  UNIQUE (product_name),
                          CONSTRAINT chk_products_price CHECK (price >= 0)
) ENGINE = InnoDB;

-- Customers used for checkout data
CREATE TABLE customers (
                           customer_id INT          NOT NULL AUTO_INCREMENT,
                           first_name  VARCHAR(50)  NOT NULL,
                           last_name   VARCHAR(50)  NOT NULL,
                           postal_code VARCHAR(10)  NOT NULL,
                           email       VARCHAR(100) NULL,
                           PRIMARY KEY (customer_id),
                           CONSTRAINT uk_customers_email UNIQUE (email)
) ENGINE = InnoDB;

-- Orders link a customer to a product (used for JOIN + transaction tests)
CREATE TABLE orders (
                        order_id     INT         NOT NULL AUTO_INCREMENT,
                        customer_id  INT         NOT NULL,
                        product_id   INT         NOT NULL,
                        quantity     INT         NOT NULL DEFAULT 1,
                        order_status VARCHAR(20) NOT NULL DEFAULT 'PLACED',
                        created_at   TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        PRIMARY KEY (order_id),
                        CONSTRAINT fk_orders_customer FOREIGN KEY (customer_id) REFERENCES customers (customer_id),
                        CONSTRAINT fk_orders_product  FOREIGN KEY (product_id)  REFERENCES products (product_id),
                        CONSTRAINT chk_orders_quantity CHECK (quantity > 0),
                        CONSTRAINT chk_orders_status   CHECK (order_status IN ('PLACED', 'SHIPPED', 'CANCELLED'))
) ENGINE = InnoDB;