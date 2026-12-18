-- Black Horse Mall checkout. Amounts are in cents. Re-running preserves existing accounts and orders.
SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS hmall_demo_user CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS hmall_demo_trade CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS hmall_demo_pay CHARACTER SET utf8mb4;
USE hmall_demo_user;

CREATE TABLE IF NOT EXISTS account (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    pay_hash VARCHAR(100) NOT NULL,
    role_name VARCHAR(16) NOT NULL,
    balance INT NOT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS address (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    contact VARCHAR(60) NOT NULL,
    mobile VARCHAR(20) NOT NULL,
    province VARCHAR(60) NOT NULL,
    city VARCHAR(60) NOT NULL,
    town VARCHAR(60) NOT NULL,
    street VARCHAR(240) NOT NULL,
    is_default BOOLEAN NOT NULL,
    INDEX ix_address_user (user_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS wallet_debit (
    pay_id BIGINT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    amount INT NOT NULL,
    create_time DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
) ENGINE=InnoDB;

-- Classroom accounts Jack/123, Rose/123 and admin/admin123. Payment password 123456.
INSERT IGNORE INTO account(id,username,password_hash,pay_hash,role_name,balance) VALUES
(1,'Jack','$2a$10$L1GDjD6HMRbIvh1jar4NbuS08yRLd4zRGRp3J20KyqEJtU2MKW/wq','$2a$10$pIL966GY1NImkEIaRMG1Uu2AdOKC9l1c3KIedl7lFhbJfOf4H6eOm','user',10000000),
(2,'Rose','$2a$10$L1GDjD6HMRbIvh1jar4NbuS08yRLd4zRGRp3J20KyqEJtU2MKW/wq','$2a$10$pIL966GY1NImkEIaRMG1Uu2AdOKC9l1c3KIedl7lFhbJfOf4H6eOm','user',10000000),
(3,'admin','$2a$10$3DjjS0xOMi1g06qWRKV0Ou409RJcvnatAYvwq0/Af6kXDsuDPhMSe','$2a$10$pIL966GY1NImkEIaRMG1Uu2AdOKC9l1c3KIedl7lFhbJfOf4H6eOm','admin',10000000);

INSERT IGNORE INTO address(id,user_id,contact,mobile,province,city,town,street,is_default) VALUES
(61,1,'杰克','13800000001','上海','上海市','浦东新区','航头路 1 号',1),
(63,2,'罗丝','13800000002','广东','深圳市','南山区','学府路 2 号',1),
(65,3,'管理员','13800000003','北京','北京市','海淀区','学院路 3 号',1);

CREATE TABLE IF NOT EXISTS undo_log (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    branch_id BIGINT NOT NULL,
    xid VARCHAR(128) NOT NULL,
    context VARCHAR(128) NOT NULL,
    rollback_info LONGBLOB NOT NULL,
    log_status INT NOT NULL,
    log_created DATETIME(6) NOT NULL,
    log_modified DATETIME(6) NOT NULL,
    UNIQUE KEY ux_undo_log (xid, branch_id)
) ENGINE=InnoDB;

USE hmall_demo_trade;

CREATE TABLE IF NOT EXISTS trade_order (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    address_id BIGINT NOT NULL,
    address_snapshot TEXT NOT NULL,
    total_fee INT NOT NULL,
    payment_type TINYINT NOT NULL,
    status TINYINT NOT NULL COMMENT '1 pending, 2 paid, 5 cancelled, 6 payment claimed',
    create_time DATETIME(6) NOT NULL,
    expire_time DATETIME(6) NOT NULL,
    pay_time DATETIME(6) NULL,
    INDEX ix_expiry (status, expire_time, id),
    INDEX ix_order_user (user_id, id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS order_detail (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    item_id BIGINT NOT NULL,
    num INT NOT NULL,
    price INT NOT NULL,
    name VARCHAR(400) NOT NULL,
    image TEXT,
    spec TEXT,
    UNIQUE KEY ux_order_item (order_id, item_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS trade_outbox (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    routing_key VARCHAR(64) NOT NULL,
    payload TEXT NOT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS undo_log (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    branch_id BIGINT NOT NULL,
    xid VARCHAR(128) NOT NULL,
    context VARCHAR(128) NOT NULL,
    rollback_info LONGBLOB NOT NULL,
    log_status INT NOT NULL,
    log_created DATETIME(6) NOT NULL,
    log_modified DATETIME(6) NOT NULL,
    UNIQUE KEY ux_undo_log (xid, branch_id)
) ENGINE=InnoDB;

USE hmall_demo_pay;

CREATE TABLE IF NOT EXISTS pay_order (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_id BIGINT NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    amount INT NOT NULL,
    status TINYINT NOT NULL COMMENT '1 pending, 2 paid',
    event_pending BOOLEAN NOT NULL DEFAULT FALSE,
    pay_time DATETIME(6) NULL,
    INDEX ix_payment_event (event_pending, id),
    INDEX ix_payment_user (user_id, id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS undo_log (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    branch_id BIGINT NOT NULL,
    xid VARCHAR(128) NOT NULL,
    context VARCHAR(128) NOT NULL,
    rollback_info LONGBLOB NOT NULL,
    log_status INT NOT NULL,
    log_created DATETIME(6) NOT NULL,
    log_modified DATETIME(6) NOT NULL,
    UNIQUE KEY ux_undo_log (xid, branch_id)
) ENGINE=InnoDB;
