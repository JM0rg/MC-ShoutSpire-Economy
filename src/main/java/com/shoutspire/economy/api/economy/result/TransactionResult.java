package com.shoutspire.economy.api.economy.result;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Immutable result object for economy transactions.
 * Follows Result Pattern for explicit error handling.
 * 
 * Enterprise Pattern: Result Pattern + Value Object
 */
public final class TransactionResult {
    
    private final TransactionStatus status;
    private final BigDecimal amount;
    private final BigDecimal balanceBefore;
    private final BigDecimal balanceAfter;
    private final String message;
    private final Throwable error;
    
    private TransactionResult(Builder builder) {
        this.status = builder.status;
        this.amount = builder.amount;
        this.balanceBefore = builder.balanceBefore;
        this.balanceAfter = builder.balanceAfter;
        this.message = builder.message;
        this.error = builder.error;
    }
    
    /**
     * Create a successful transaction result
     */
    public static TransactionResult success(BigDecimal amount, BigDecimal balanceBefore, BigDecimal balanceAfter) {
        return new Builder()
                .status(TransactionStatus.SUCCESS)
                .amount(amount)
                .balanceBefore(balanceBefore)
                .balanceAfter(balanceAfter)
                .build();
    }
    
    /**
     * Create a failed transaction result
     */
    public static TransactionResult failure(TransactionStatus status, String message) {
        return new Builder()
                .status(status)
                .message(message)
                .build();
    }
    
    /**
     * Create a failed transaction result with error
     */
    public static TransactionResult error(String message, Throwable error) {
        return new Builder()
                .status(TransactionStatus.ERROR)
                .message(message)
                .error(error)
                .build();
    }
    
    // Getters
    public TransactionStatus getStatus() { return status; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getBalanceBefore() { return balanceBefore; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public String getMessage() { return message; }
    public Optional<Throwable> getError() { return Optional.ofNullable(error); }
    
    public boolean isSuccess() { return status == TransactionStatus.SUCCESS; }
    public boolean isFailure() { return !isSuccess(); }
    
    @Override
    public String toString() {
        return String.format("TransactionResult{status=%s, amount=%s, message='%s'}", 
                status, amount, message);
    }
    
    /**
     * Builder for TransactionResult
     */
    public static class Builder {
        private TransactionStatus status;
        private BigDecimal amount;
        private BigDecimal balanceBefore;
        private BigDecimal balanceAfter;
        private String message;
        private Throwable error;
        
        public Builder status(TransactionStatus status) {
            this.status = status;
            return this;
        }
        
        public Builder amount(BigDecimal amount) {
            this.amount = amount;
            return this;
        }
        
        public Builder balanceBefore(BigDecimal balanceBefore) {
            this.balanceBefore = balanceBefore;
            return this;
        }
        
        public Builder balanceAfter(BigDecimal balanceAfter) {
            this.balanceAfter = balanceAfter;
            return this;
        }
        
        public Builder message(String message) {
            this.message = message;
            return this;
        }
        
        public Builder error(Throwable error) {
            this.error = error;
            return this;
        }
        
        public TransactionResult build() {
            if (status == null) {
                throw new IllegalStateException("Status is required");
            }
            return new TransactionResult(this);
        }
    }
}
