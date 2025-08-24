package com.shoutspire.economy.api.storage;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Storage service interface for data persistence operations.
 * Provides abstraction over different storage backends.
 * 
 * Enterprise Pattern: Repository Pattern + Data Access Layer
 */
public interface StorageService extends AutoCloseable {
    
    /**
     * Initialize the storage service
     * @throws StorageException if initialization fails
     */
    void initialize() throws StorageException;
    
    /**
     * Get player balance asynchronously
     * @param playerId Player UUID
     * @return Future containing the balance
     */
    CompletableFuture<BigDecimal> getBalanceAsync(UUID playerId);
    
    /**
     * Set player balance asynchronously
     * @param playerId Player UUID
     * @param balance New balance
     * @return Future indicating completion
     */
    CompletableFuture<Void> setBalanceAsync(UUID playerId, BigDecimal balance);
    
    /**
     * Get multiple player balances asynchronously
     * @param playerIds Collection of player UUIDs
     * @return Future containing map of player ID to balance
     */
    CompletableFuture<Map<UUID, BigDecimal>> getBalancesAsync(Iterable<UUID> playerIds);
    
    /**
     * Batch update player balances asynchronously
     * @param balances Map of player ID to new balance
     * @return Future indicating completion
     */
    CompletableFuture<Void> setBalancesAsync(Map<UUID, BigDecimal> balances);
    
    /**
     * Check if player exists in storage
     * @param playerId Player UUID
     * @return Future containing existence check result
     */
    CompletableFuture<Boolean> playerExistsAsync(UUID playerId);
    
    /**
     * Create a new player record
     * @param playerId Player UUID
     * @param initialBalance Initial balance
     * @return Future indicating completion
     */
    CompletableFuture<Void> createPlayerAsync(UUID playerId, BigDecimal initialBalance);
    
    /**
     * Delete a player record
     * @param playerId Player UUID
     * @return Future indicating completion
     */
    CompletableFuture<Void> deletePlayerAsync(UUID playerId);
    
    /**
     * Save all pending changes
     * @return Future indicating completion
     */
    CompletableFuture<Void> saveAllAsync();
    
    /**
     * Get storage statistics
     * @return Storage statistics
     */
    StorageStats getStats();
    
    /**
     * Perform health check on storage
     * @return Future containing health check result
     */
    CompletableFuture<Boolean> healthCheck();
    
    /**
     * Close the storage service and release resources
     */
    @Override
    void close() throws StorageException;
}
