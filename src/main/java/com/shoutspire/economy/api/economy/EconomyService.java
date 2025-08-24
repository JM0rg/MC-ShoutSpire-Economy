package com.shoutspire.economy.api.economy;

import com.shoutspire.economy.api.economy.result.TransactionResult;
import org.bukkit.entity.Player;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Core economy service interface following Interface Segregation Principle.
 * Provides clean abstraction for economy operations with async support.
 * 
 * Enterprise Pattern: Service Layer + Command Pattern
 */
public interface EconomyService {
    
    /**
     * Get player's balance asynchronously
     * @param playerId Player UUID
     * @return Future containing the balance
     */
    CompletableFuture<BigDecimal> getBalanceAsync(UUID playerId);
    
    /**
     * Get player's balance synchronously (for compatibility)
     * @param playerId Player UUID
     * @return Current balance
     */
    BigDecimal getBalance(UUID playerId);
    
    /**
     * Get player's balance
     * @param player Player instance
     * @return Current balance
     */
    default BigDecimal getBalance(Player player) {
        return getBalance(player.getUniqueId());
    }
    
    /**
     * Set player's balance
     * @param playerId Player UUID
     * @param amount New balance amount
     * @return Transaction result
     */
    CompletableFuture<TransactionResult> setBalanceAsync(UUID playerId, BigDecimal amount);
    
    /**
     * Add to player's balance
     * @param playerId Player UUID
     * @param amount Amount to add
     * @return Transaction result
     */
    CompletableFuture<TransactionResult> addBalanceAsync(UUID playerId, BigDecimal amount);
    
    /**
     * Remove from player's balance
     * @param playerId Player UUID
     * @param amount Amount to remove
     * @return Transaction result
     */
    CompletableFuture<TransactionResult> removeBalanceAsync(UUID playerId, BigDecimal amount);
    
    /**
     * Transfer money between players
     * @param fromPlayerId Source player UUID
     * @param toPlayerId Target player UUID
     * @param amount Amount to transfer
     * @return Transaction result
     */
    CompletableFuture<TransactionResult> transferAsync(UUID fromPlayerId, UUID toPlayerId, BigDecimal amount);
    
    /**
     * Check if player has sufficient funds
     * @param playerId Player UUID
     * @param amount Amount to check
     * @return True if player has sufficient funds
     */
    boolean hasSufficientFunds(UUID playerId, BigDecimal amount);
    
    /**
     * Format balance for display
     * @param amount Balance amount
     * @return Formatted string
     */
    String formatBalance(BigDecimal amount);
    
    /**
     * Get currency name (singular)
     * @return Currency name
     */
    String getCurrencyNameSingular();
    
    /**
     * Get currency name (plural)
     * @return Currency name
     */
    String getCurrencyNamePlural();
    
    /**
     * Get maximum allowed balance
     * @return Maximum balance
     */
    BigDecimal getMaxBalance();
    
    /**
     * Get starting balance for new players
     * @return Starting balance
     */
    BigDecimal getStartingBalance();
}
