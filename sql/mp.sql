-- Standalone MyBatis-Plus exercise. Synthetic fixtures only.
SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS mp CHARACTER SET utf8mb4;
USE mp;

CREATE TABLE IF NOT EXISTS `user` (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(128) NOT NULL,
    phone VARCHAR(20),
    info JSON NOT NULL,
    status INT DEFAULT 1,
    balance INT,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS address (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT,
    province VARCHAR(10),
    city VARCHAR(10),
    town VARCHAR(10),
    mobile VARCHAR(255),
    street VARCHAR(255),
    contact VARCHAR(255),
    is_default BIT(1) DEFAULT b'0',
    notes VARCHAR(255),
    deleted BIT(1) DEFAULT b'0',
    INDEX ix_address_user (user_id)
) ENGINE=InnoDB;

INSERT IGNORE INTO `user` (id,username,password,info,status,balance) VALUES
(1,'Jack','demo','{"age":25,"intro":"示例用户一","gender":"male"}',1,16000),
(2,'Rose','demo','{"age":23,"intro":"示例用户二","gender":"female"}',1,600),
(3,'Hope','demo','{"age":29,"intro":"示例用户三","gender":"female"}',1,100000),
(4,'Thomas','demo','{"age":31,"intro":"示例用户四","gender":"male"}',2,0);

INSERT IGNORE INTO address (id,user_id,province,city,town,street,contact,is_default,deleted) VALUES
(1,1,'北京','北京市','海淀区','示例路 1 号','Jack',1,0),
(2,1,'上海','上海市','浦东新区','示例路 2 号','Jack',0,0),
(3,1,'北京','北京市','朝阳区','已删除的示例地址','Jack',0,1),
(4,2,'广东','深圳市','南山区','示例路 3 号','Rose',1,0),
(5,3,'浙江','杭州市','西湖区','示例路 4 号','Hope',1,0),
(6,4,'四川','成都市','武侯区','示例路 5 号','Thomas',1,0);
