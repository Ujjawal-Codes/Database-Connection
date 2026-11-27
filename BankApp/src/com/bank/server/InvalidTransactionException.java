package com.bank.server;

/**
 * Task 6: Custom exception for invalid transactions
 * (insufficient balance, bad amount, unknown account, ...).
 */
public class InvalidTransactionException extends Exception {

    private static final long serialVersionUID = 1L;

    public InvalidTransactionException(String message) {
        super(message);
    }
}
