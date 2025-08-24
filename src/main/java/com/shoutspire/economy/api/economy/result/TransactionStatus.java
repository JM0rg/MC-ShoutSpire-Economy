package com.shoutspire.economy.api.economy.result;

/**
 * Enumeration of possible transaction statuses.
 * Provides type-safe status representation.
 * 
 * Enterprise Pattern: Enumeration + Type Safety
 */
public enum TransactionStatus {
    
    /**
     * Transaction completed successfully
     */
    SUCCESS("Transaction completed successfully"),
    
    /**
     * Insufficient funds for the transaction
     */
    INSUFFICIENT_FUNDS("Insufficient funds"),
    
    /**
     * Amount would exceed maximum balance
     */
    BALANCE_LIMIT_EXCEEDED("Balance limit exceeded"),
    
    /**
     * Invalid amount (negative or zero where not allowed)
     */
    INVALID_AMOUNT("Invalid amount"),
    
    /**
     * Player not found
     */
    PLAYER_NOT_FOUND("Player not found"),
    
    /**
     * Database or storage error
     */
    STORAGE_ERROR("Storage error"),
    
    /**
     * General error occurred
     */
    ERROR("An error occurred"),
    
    /**
     * Transaction was cancelled
     */
    CANCELLED("Transaction cancelled");
    
    private final String defaultMessage;
    
    TransactionStatus(String defaultMessage) {
        this.defaultMessage = defaultMessage;
    }
    
    /**
     * Get the default message for this status
     * @return Default message
     */
    public String getDefaultMessage() {
        return defaultMessage;
    }
    
    /**
     * Check if this status represents a successful transaction
     * @return True if successful
     */
    public boolean isSuccess() {
        return this == SUCCESS;
    }
    
    /**
     * Check if this status represents a failure
     * @return True if failure
     */
    public boolean isFailure() {
        return !isSuccess();
    }
}
