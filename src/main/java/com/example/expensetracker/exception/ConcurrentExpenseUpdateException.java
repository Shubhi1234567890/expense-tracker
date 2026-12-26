package com.example.expensetracker.exception;

public class ConcurrentExpenseUpdateException
        extends RuntimeException {

    public ConcurrentExpenseUpdateException(String message) {
        super(message);
    }
}