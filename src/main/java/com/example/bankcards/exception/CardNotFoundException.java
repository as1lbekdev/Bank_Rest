package com.example.bankcards.exception;

public class CardNotFoundException extends ResourceNotFoundException{
    public CardNotFoundException(String message) {
        super(message);
    }

    public CardNotFoundException(Long cardId) {
        super("Card not found with id: " + cardId);
    }
}
