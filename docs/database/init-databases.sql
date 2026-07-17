-- Initialize all CommerceFlow databases for Docker Compose
-- Run automatically when postgres container starts

CREATE USER IF NOT EXISTS commerceflow WITH PASSWORD 'commerceflow' CREATEDB;

CREATE DATABASE auth_db OWNER commerceflow;
CREATE DATABASE user_db OWNER commerceflow;
CREATE DATABASE product_db OWNER commerceflow;
CREATE DATABASE inventory_db OWNER commerceflow;
CREATE DATABASE cart_db OWNER commerceflow;
CREATE DATABASE order_db OWNER commerceflow;
CREATE DATABASE payment_db OWNER commerceflow;
CREATE DATABASE notification_db OWNER commerceflow;
CREATE DATABASE review_db OWNER commerceflow;
CREATE DATABASE recommendation_db OWNER commerceflow;
CREATE DATABASE analytics_db OWNER commerceflow;

GRANT ALL PRIVILEGES ON DATABASE auth_db TO commerceflow;
GRANT ALL PRIVILEGES ON DATABASE user_db TO commerceflow;
GRANT ALL PRIVILEGES ON DATABASE product_db TO commerceflow;
GRANT ALL PRIVILEGES ON DATABASE inventory_db TO commerceflow;
GRANT ALL PRIVILEGES ON DATABASE cart_db TO commerceflow;
GRANT ALL PRIVILEGES ON DATABASE order_db TO commerceflow;
GRANT ALL PRIVILEGES ON DATABASE payment_db TO commerceflow;
GRANT ALL PRIVILEGES ON DATABASE notification_db TO commerceflow;
GRANT ALL PRIVILEGES ON DATABASE review_db TO commerceflow;
GRANT ALL PRIVILEGES ON DATABASE recommendation_db TO commerceflow;
GRANT ALL PRIVILEGES ON DATABASE analytics_db TO commerceflow;
