package com.shoutspire.economy.managers;

import com.shoutspire.economy.ShoutSpireEconomy;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * Manages the core economy operations
 */
public class EconomyManager {
    
    private final ShoutSpireEconomy plugin;
    
    public EconomyManager(ShoutSpireEconomy plugin) {
        this.plugin = plugin;
    }
    
    /**
     * Get a player's virtual balance
     */
    public double getBalance(UUID playerUuid) {
        return plugin.getDataManager().getBalance(playerUuid);
    }
    
    /**
     * Get a player's virtual balance
     */
    public double getBalance(Player player) {
        return getBalance(player.getUniqueId());
    }
    
    /**
     * Set a player's virtual balance
     */
    public void setBalance(UUID playerUuid, double amount) {
        double maxBalance = plugin.getConfig().getDouble("banking.max-balance", 1000000);
        double finalAmount = Math.min(Math.max(0, amount), maxBalance);
        plugin.getDataManager().setBalance(playerUuid, finalAmount);
        
        // Update balance display if player is online
        Player player = plugin.getServer().getPlayer(playerUuid);
        if (player != null) {
            plugin.getBalanceDisplayManager().updateDisplay(player);
        }
        
        // Log balance change if debug is enabled
        if (plugin.getConfig().getBoolean("debug.log-balance-changes", false)) {
            plugin.getLogger().info("Set balance for " + playerUuid + " to " + finalAmount);
        }
    }
    
    /**
     * Set a player's virtual balance
     */
    public void setBalance(Player player, double amount) {
        setBalance(player.getUniqueId(), amount);
    }
    
    /**
     * Add to a player's virtual balance
     */
    public void addBalance(UUID playerUuid, double amount) {
        if (amount <= 0) return;
        
        double currentBalance = getBalance(playerUuid);
        setBalance(playerUuid, currentBalance + amount);
    }
    
    /**
     * Add to a player's virtual balance
     */
    public void addBalance(Player player, double amount) {
        addBalance(player.getUniqueId(), amount);
    }
    
    /**
     * Remove from a player's virtual balance
     */
    public boolean removeBalance(UUID playerUuid, double amount) {
        if (amount <= 0) return true;
        
        double currentBalance = getBalance(playerUuid);
        if (currentBalance >= amount) {
            setBalance(playerUuid, currentBalance - amount);
            return true;
        }
        return false;
    }
    
    /**
     * Remove from a player's virtual balance
     */
    public boolean removeBalance(Player player, double amount) {
        return removeBalance(player.getUniqueId(), amount);
    }
    
    /**
     * Check if a player has enough virtual balance
     */
    public boolean hasBalance(UUID playerUuid, double amount) {
        return getBalance(playerUuid) >= amount;
    }
    
    /**
     * Check if a player has enough virtual balance
     */
    public boolean hasBalance(Player player, double amount) {
        return hasBalance(player.getUniqueId(), amount);
    }
    
    /**
     * Transfer virtual balance between players
     */
    public boolean transferBalance(UUID fromUuid, UUID toUuid, double amount) {
        if (amount <= 0) return false;
        
        if (hasBalance(fromUuid, amount)) {
            removeBalance(fromUuid, amount);
            addBalance(toUuid, amount);
            return true;
        }
        return false;
    }
    
    /**
     * Transfer virtual balance between players
     */
    public boolean transferBalance(Player from, Player to, double amount) {
        return transferBalance(from.getUniqueId(), to.getUniqueId(), amount);
    }
    
    /**
     * Format a balance amount for display
     */
    public String formatBalance(double balance) {
        String singular = plugin.getConfig().getString("economy-integration.currency-name.singular", "Gold Coin");
        String plural = plugin.getConfig().getString("economy-integration.currency-name.plural", "Gold Coins");
        
        if (balance == 1.0) {
            return String.format("%.0f %s", balance, singular);
        } else {
            return String.format("%.0f %s", balance, plural);
        }
    }
    
    /**
     * Get the currency symbol
     */
    public String getCurrencySymbol() {
        return plugin.getConfig().getString("economy-integration.vault-currency-symbol", "GC");
    }
    
    /**
     * Get the singular currency name
     */
    public String getCurrencyNameSingular() {
        return plugin.getConfig().getString("economy-integration.currency-name.singular", "Gold Coin");
    }
    
    /**
     * Get the plural currency name
     */
    public String getCurrencyNamePlural() {
        return plugin.getConfig().getString("economy-integration.currency-name.plural", "Gold Coins");
    }
    
    /**
     * Initialize a new player's economy data
     */
    public void initializePlayer(UUID playerUuid) {
        if (getBalance(playerUuid) == 0.0) {
            double startingBalance = plugin.getConfig().getDouble("banking.starting-balance", 0.0);
            if (startingBalance > 0) {
                setBalance(playerUuid, startingBalance);
            }
        }
    }
    
    /**
     * Initialize a new player's economy data
     */
    public void initializePlayer(Player player) {
        initializePlayer(player.getUniqueId());
    }
}
