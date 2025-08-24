package com.shoutspire.economy.services.economy;

import com.shoutspire.economy.api.economy.EconomyService;
import com.shoutspire.economy.api.economy.result.TransactionResult;
import com.shoutspire.economy.api.economy.result.TransactionStatus;
import com.shoutspire.economy.api.storage.StorageService;
import com.shoutspire.economy.core.config.ConfigurationManager;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.logging.Logger;

/**
 * Implementation of EconomyService with caching and validation.
 * Provides robust economy operations with proper error handling.
 * 
 * Enterprise Pattern: Service Implementation + Caching + Validation
 */
public class EconomyServiceImpl implements EconomyService {
    
    private final JavaPlugin plugin;
    private final ConfigurationManager config;
    private final StorageService storage;
    private final Logger logger;
    private final DecimalFormat currencyFormatter;
    
    // Cache for frequently accessed balances
    private final ConcurrentMap<UUID, BigDecimal> balanceCache = new ConcurrentHashMap<>();
    
    public EconomyServiceImpl(JavaPlugin plugin, ConfigurationManager config, StorageService storage) {
        this.plugin = plugin;
        this.config = config;
        this.storage = storage;
        this.logger = plugin.getLogger();
        this.currencyFormatter = new DecimalFormat("#,##0.00");
    }
    
    @Override
    public CompletableFuture<BigDecimal> getBalanceAsync(UUID playerId) {
        if (playerId == null) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Player ID cannot be null"));
        }
        
        // Check cache first
        BigDecimal cachedBalance = balanceCache.get(playerId);
        if (cachedBalance != null) {
            return CompletableFuture.completedFuture(cachedBalance);
        }
        
        // Fetch from storage
        return storage.getBalanceAsync(playerId)
                .thenApply(balance -> {
                    // Cache the result
                    balanceCache.put(playerId, balance);
                    return balance;
                })
                .exceptionally(throwable -> {
                    logger.warning("Failed to get balance for " + playerId + ": " + throwable.getMessage());
                    // Return starting balance as fallback
                    return config.getStartingBalance();
                });
    }
    
    @Override
    public BigDecimal getBalance(UUID playerId) {
        try {
            return getBalanceAsync(playerId).join();
        } catch (Exception e) {
            logger.warning("Synchronous balance fetch failed for " + playerId + ": " + e.getMessage());
            return config.getStartingBalance();
        }
    }
    
    @Override
    public CompletableFuture<TransactionResult> setBalanceAsync(UUID playerId, BigDecimal amount) {
        return validateTransaction(playerId, amount)
                .thenCompose(validation -> {
                    if (validation.isFailure()) {
                        return CompletableFuture.completedFuture(validation);
                    }
                    
                    return getBalanceAsync(playerId)
                            .thenCompose(currentBalance -> {
                                BigDecimal clampedAmount = clampAmount(amount);
                                
                                return storage.setBalanceAsync(playerId, clampedAmount)
                                        .thenApply(unused -> {
                                            // Update cache
                                            balanceCache.put(playerId, clampedAmount);
                                            
                                            // Update display if player is online
                                            updatePlayerDisplay(playerId);
                                            
                                            // Log if enabled
                                            logBalanceChange(playerId, "SET", currentBalance, clampedAmount);
                                            
                                            return TransactionResult.success(clampedAmount, currentBalance, clampedAmount);
                                        });
                            });
                })
                .exceptionally(throwable -> 
                        TransactionResult.error("Failed to set balance: " + throwable.getMessage(), throwable));
    }
    
    @Override
    public CompletableFuture<TransactionResult> addBalanceAsync(UUID playerId, BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            return CompletableFuture.completedFuture(
                    TransactionResult.failure(TransactionStatus.INVALID_AMOUNT, "Amount must be positive"));
        }
        
        return getBalanceAsync(playerId)
                .thenCompose(currentBalance -> {
                    BigDecimal newBalance = currentBalance.add(amount);
                    
                    // Check balance limit
                    if (newBalance.compareTo(config.getMaxBalance()) > 0) {
                        return CompletableFuture.completedFuture(
                                TransactionResult.failure(TransactionStatus.BALANCE_LIMIT_EXCEEDED, 
                                        "Balance would exceed maximum limit"));
                    }
                    
                    return setBalanceAsync(playerId, newBalance)
                            .thenApply(result -> {
                                if (result.isSuccess()) {
                                    return TransactionResult.success(amount, currentBalance, newBalance);
                                }
                                return result;
                            });
                });
    }
    
    @Override
    public CompletableFuture<TransactionResult> removeBalanceAsync(UUID playerId, BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            return CompletableFuture.completedFuture(
                    TransactionResult.failure(TransactionStatus.INVALID_AMOUNT, "Amount must be positive"));
        }
        
        return getBalanceAsync(playerId)
                .thenCompose(currentBalance -> {
                    if (currentBalance.compareTo(amount) < 0) {
                        return CompletableFuture.completedFuture(
                                TransactionResult.failure(TransactionStatus.INSUFFICIENT_FUNDS, 
                                        "Insufficient funds for transaction"));
                    }
                    
                    BigDecimal newBalance = currentBalance.subtract(amount);
                    
                    return setBalanceAsync(playerId, newBalance)
                            .thenApply(result -> {
                                if (result.isSuccess()) {
                                    return TransactionResult.success(amount, currentBalance, newBalance);
                                }
                                return result;
                            });
                });
    }
    
    @Override
    public CompletableFuture<TransactionResult> transferAsync(UUID fromPlayerId, UUID toPlayerId, BigDecimal amount) {
        if (fromPlayerId.equals(toPlayerId)) {
            return CompletableFuture.completedFuture(
                    TransactionResult.failure(TransactionStatus.INVALID_AMOUNT, "Cannot transfer to self"));
        }
        
        return removeBalanceAsync(fromPlayerId, amount)
                .thenCompose(removeResult -> {
                    if (removeResult.isFailure()) {
                        return CompletableFuture.completedFuture(removeResult);
                    }
                    
                    return addBalanceAsync(toPlayerId, amount)
                            .thenCompose(addResult -> {
                                if (addResult.isFailure()) {
                                    // Rollback the removal
                                    return addBalanceAsync(fromPlayerId, amount)
                                            .thenApply(rollbackResult -> 
                                                    TransactionResult.failure(TransactionStatus.ERROR, 
                                                            "Transfer failed, funds restored"));
                                }
                                
                                return CompletableFuture.completedFuture(
                                        TransactionResult.success(amount, removeResult.getBalanceBefore(), 
                                                removeResult.getBalanceAfter()));
                            });
                });
    }
    
    @Override
    public boolean hasSufficientFunds(UUID playerId, BigDecimal amount) {
        BigDecimal balance = getBalance(playerId);
        return balance.compareTo(amount) >= 0;
    }
    
    @Override
    public String formatBalance(BigDecimal amount) {
        String formattedAmount = currencyFormatter.format(amount);
        String currencyName = amount.compareTo(BigDecimal.ONE) == 0 ? 
                getCurrencyNameSingular() : getCurrencyNamePlural();
        return formattedAmount + " " + currencyName;
    }
    
    @Override
    public String getCurrencyNameSingular() {
        return config.getCurrencyNameSingular();
    }
    
    @Override
    public String getCurrencyNamePlural() {
        return config.getCurrencyNamePlural();
    }
    
    @Override
    public BigDecimal getMaxBalance() {
        return config.getMaxBalance();
    }
    
    @Override
    public BigDecimal getStartingBalance() {
        return config.getStartingBalance();
    }
    
    /**
     * Validate transaction parameters
     */
    private CompletableFuture<TransactionResult> validateTransaction(UUID playerId, BigDecimal amount) {
        if (playerId == null) {
            return CompletableFuture.completedFuture(
                    TransactionResult.failure(TransactionStatus.PLAYER_NOT_FOUND, "Player ID cannot be null"));
        }
        
        if (amount == null) {
            return CompletableFuture.completedFuture(
                    TransactionResult.failure(TransactionStatus.INVALID_AMOUNT, "Amount cannot be null"));
        }
        
        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            return CompletableFuture.completedFuture(
                    TransactionResult.failure(TransactionStatus.INVALID_AMOUNT, "Amount cannot be negative"));
        }
        
        return CompletableFuture.completedFuture(TransactionResult.success(amount, BigDecimal.ZERO, BigDecimal.ZERO));
    }
    
    /**
     * Clamp amount to valid range
     */
    private BigDecimal clampAmount(BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            return BigDecimal.ZERO;
        }
        if (amount.compareTo(config.getMaxBalance()) > 0) {
            return config.getMaxBalance();
        }
        return amount;
    }
    
    /**
     * Update player display if online
     */
    private void updatePlayerDisplay(UUID playerId) {
        Player player = plugin.getServer().getPlayer(playerId);
        if (player != null && player.isOnline()) {
            // TODO: Update balance display using display service
            // This would be implemented when the display manager is refactored
        }
    }
    
    /**
     * Log balance changes if enabled
     */
    private void logBalanceChange(UUID playerId, String operation, BigDecimal before, BigDecimal after) {
        if (config.isLogBalanceChanges()) {
            logger.info(String.format("Balance %s for %s: %s -> %s", 
                    operation, playerId, before, after));
        }
    }
}
