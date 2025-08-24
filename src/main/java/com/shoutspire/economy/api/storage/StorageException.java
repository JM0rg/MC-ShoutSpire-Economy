package com.shoutspire.economy.api.storage;

/**
 * Exception thrown when storage operations fail.
 * Provides specific error context for storage-related issues.
 * 
 * Enterprise Pattern: Custom Exception + Error Context
 */
public class StorageException extends Exception {
    
    private final StorageErrorType errorType;
    
    public StorageException(String message) {
        super(message);
        this.errorType = StorageErrorType.GENERAL;
    }
    
    public StorageException(String message, Throwable cause) {
        super(message, cause);
        this.errorType = StorageErrorType.GENERAL;
    }
    
    public StorageException(StorageErrorType errorType, String message) {
        super(message);
        this.errorType = errorType;
    }
    
    public StorageException(StorageErrorType errorType, String message, Throwable cause) {
        super(message, cause);
        this.errorType = errorType;
    }
    
    /**
     * Get the specific error type
     * @return Error type
     */
    public StorageErrorType getErrorType() {
        return errorType;
    }
    
    /**
     * Check if this is a connection-related error
     * @return True if connection error
     */
    public boolean isConnectionError() {
        return errorType == StorageErrorType.CONNECTION_FAILED || 
               errorType == StorageErrorType.CONNECTION_TIMEOUT;
    }
    
    /**
     * Check if this is a data-related error
     * @return True if data error
     */
    public boolean isDataError() {
        return errorType == StorageErrorType.DATA_CORRUPTION || 
               errorType == StorageErrorType.CONSTRAINT_VIOLATION;
    }
    
    /**
     * Types of storage errors
     */
    public enum StorageErrorType {
        GENERAL,
        CONNECTION_FAILED,
        CONNECTION_TIMEOUT,
        INITIALIZATION_FAILED,
        DATA_CORRUPTION,
        CONSTRAINT_VIOLATION,
        TRANSACTION_FAILED,
        BACKUP_FAILED,
        MIGRATION_FAILED
    }
}
