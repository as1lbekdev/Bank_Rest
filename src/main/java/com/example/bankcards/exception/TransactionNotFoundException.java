package com.example.bankcards.exception;

public class TransactionNotFoundException extends ResourceNotFoundException{
    public TransactionNotFoundException(String message) {
        super(message);
    }

    public TransactionNotFoundException(Long transactionId) {
        super("Transaction not found with id: " + transactionId);
    }
}
