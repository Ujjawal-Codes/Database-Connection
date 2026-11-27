-- Assignment 6: Bank database (safe to run more than once)

CREATE DATABASE IF NOT EXISTS bankdb;
USE bankdb;

-- Customer accounts
CREATE TABLE IF NOT EXISTS accounts (
    account_no   INT            PRIMARY KEY,
    holder_name  VARCHAR(100)   NOT NULL,
    pin          CHAR(4)        NOT NULL,
    balance      DECIMAL(15,2)  NOT NULL DEFAULT 0.00
) ENGINE=InnoDB;

-- Transaction history (one row per deposit / withdrawal)
CREATE TABLE IF NOT EXISTS transactions (
    txn_id         INT            AUTO_INCREMENT PRIMARY KEY,
    account_no     INT            NOT NULL,
    txn_type       VARCHAR(10)    NOT NULL,          -- DEPOSIT or WITHDRAW
    amount         DECIMAL(15,2)  NOT NULL,
    balance_after  DECIMAL(15,2)  NOT NULL,
    txn_time       TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (account_no) REFERENCES accounts(account_no)
) ENGINE=InnoDB;

-- Sample customers for testing (login with account number + PIN)
INSERT IGNORE INTO accounts (account_no, holder_name, pin, balance) VALUES
    (1001, 'Aarav Singh',  '1234',  5000.00),
    (1002, 'Priya Verma',  '4321', 12000.50),
    (1003, 'Rohan Mehta',  '1111',   750.00);
