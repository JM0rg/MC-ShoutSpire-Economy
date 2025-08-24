package com.shoutspire.economy.managers;

import com.shoutspire.economy.ShoutSpireEconomy;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Manages banking operations - converting between physical coins and virtual balance
 */
public class BankManager {
    
    private final ShoutSpireEconomy plugin;
    private final MiniMessage miniMessage;
    
    public BankManager(ShoutSpireEconomy plugin) {
        this.plugin = plugin;
        this.miniMessage = MiniMessage.miniMessage();
    }
    
    /**
     * Deposit physical gold coins into virtual balance
     */
    public boolean depositCoins(Player player, int amount) {
        if (amount <= 0) {
            sendMessage(player, "invalid-amount");
            return false;
        }
        
        // Count available gold coins in inventory
        int availableCoins = plugin.getGoldCoin().countGoldCoinsInInventory(player.getInventory().getContents());
        
        if (availableCoins < amount) {
            sendMessage(player, "deposit-failed");
            return false;
        }
        
        // Calculate fees if enabled
        double finalAmount = amount;
        boolean feesEnabled = plugin.getConfig().getBoolean("banking.transaction-fees.enabled", false);
        if (feesEnabled) {
            double feePercent = plugin.getConfig().getDouble("banking.transaction-fees.deposit-fee-percent", 0.0);
            double fee = amount * (feePercent / 100.0);
            finalAmount = amount - fee;
        }
        
        // Check if player would exceed max balance
        double currentBalance = plugin.getEconomyManager().getBalance(player);
        double maxBalance = plugin.getConfig().getDouble("banking.max-balance", 1000000);
        
        if (currentBalance + finalAmount > maxBalance) {
            player.sendMessage(miniMessage.deserialize(
                "<red>Deposit would exceed maximum balance limit of " + 
                plugin.getEconomyManager().formatBalance(maxBalance) + "!"
            ));
            return false;
        }
        
        // Remove physical coins from inventory
        if (plugin.getGoldCoin().removeGoldCoinsFromInventory(player.getInventory().getContents(), amount)) {
            // Add to virtual balance
            plugin.getEconomyManager().addBalance(player, finalAmount);
            
            // Send success message
            String message = plugin.getConfig().getString("messages.deposit-success", 
                "&aSuccessfully deposited &e{amount} {currency} &ato your bank account!");
            message = message.replace("{amount}", String.valueOf((int)finalAmount))
                           .replace("{currency}", plugin.getEconomyManager().getCurrencyNamePlural());
            player.sendMessage(miniMessage.deserialize(message));
            
            // Update inventory
            player.updateInventory();
            
            return true;
        }
        
        sendMessage(player, "deposit-failed");
        return false;
    }
    
    /**
     * Deposit all physical gold coins into virtual balance
     */
    public boolean depositAllCoins(Player player) {
        int availableCoins = plugin.getGoldCoin().countGoldCoinsInInventory(player.getInventory().getContents());
        
        if (availableCoins == 0) {
            sendMessage(player, "deposit-failed");
            return false;
        }
        
        return depositCoins(player, availableCoins);
    }
    
    /**
     * Withdraw virtual balance as physical gold coins
     */
    public boolean withdrawCoins(Player player, int amount) {
        if (amount <= 0) {
            sendMessage(player, "invalid-amount");
            return false;
        }
        
        // Calculate fees if enabled
        double totalCost = amount;
        boolean feesEnabled = plugin.getConfig().getBoolean("banking.transaction-fees.enabled", false);
        if (feesEnabled) {
            double feePercent = plugin.getConfig().getDouble("banking.transaction-fees.withdrawal-fee-percent", 0.0);
            double fee = amount * (feePercent / 100.0);
            totalCost = amount + fee;
        }
        
        // Check if player has enough virtual balance
        if (!plugin.getEconomyManager().hasBalance(player, totalCost)) {
            sendMessage(player, "insufficient-funds");
            return false;
        }
        
        // Check if player has enough inventory space
        if (!hasInventorySpace(player, amount)) {
            sendMessage(player, "withdraw-failed");
            return false;
        }
        
        // Remove from virtual balance
        if (plugin.getEconomyManager().removeBalance(player, totalCost)) {
            // Create physical gold coins
            ItemStack goldCoins = plugin.getGoldCoin().createGoldCoin(amount);
            
            // Add to player inventory
            player.getInventory().addItem(goldCoins);
            
            // Send success message
            String message = plugin.getConfig().getString("messages.withdraw-success", 
                "&aSuccessfully withdrew &e{amount} {currency} &afrom your bank account!");
            message = message.replace("{amount}", String.valueOf(amount))
                           .replace("{currency}", plugin.getEconomyManager().getCurrencyNamePlural());
            player.sendMessage(miniMessage.deserialize(message));
            
            return true;
        }
        
        sendMessage(player, "withdraw-failed");
        return false;
    }
    
    /**
     * Check if player has enough inventory space for the specified amount of coins
     */
    private boolean hasInventorySpace(Player player, int amount) {
        int emptySlots = 0;
        int maxStackSize = plugin.getGoldCoin().createGoldCoin(1).getMaxStackSize();
        
        for (ItemStack item : player.getInventory().getStorageContents()) {
            if (item == null) {
                emptySlots++;
            } else if (plugin.getGoldCoin().isGoldCoin(item)) {
                int spaceInStack = maxStackSize - item.getAmount();
                if (spaceInStack > 0) {
                    amount -= spaceInStack;
                }
            }
        }
        
        // Calculate how many empty slots we need
        int slotsNeeded = (int) Math.ceil((double) amount / maxStackSize);
        
        return emptySlots >= slotsNeeded;
    }
    
    /**
     * Get the maximum amount a player can withdraw based on inventory space
     */
    public int getMaxWithdrawAmount(Player player) {
        int maxStackSize = plugin.getGoldCoin().createGoldCoin(1).getMaxStackSize();
        int totalSpace = 0;
        
        for (ItemStack item : player.getInventory().getStorageContents()) {
            if (item == null) {
                totalSpace += maxStackSize;
            } else if (plugin.getGoldCoin().isGoldCoin(item)) {
                int spaceInStack = maxStackSize - item.getAmount();
                totalSpace += spaceInStack;
            }
        }
        
        // Also consider virtual balance limit
        double virtualBalance = plugin.getEconomyManager().getBalance(player);
        return Math.min(totalSpace, (int) virtualBalance);
    }
    
    /**
     * Quick deposit - right-click with gold coins to deposit them
     */
    public boolean quickDeposit(Player player, ItemStack goldCoins) {
        if (!plugin.getGoldCoin().isGoldCoin(goldCoins)) {
            return false;
        }
        
        int amount = goldCoins.getAmount();
        
        // Calculate final amount after fees
        double finalAmount = amount;
        boolean feesEnabled = plugin.getConfig().getBoolean("banking.transaction-fees.enabled", false);
        if (feesEnabled) {
            double feePercent = plugin.getConfig().getDouble("banking.transaction-fees.deposit-fee-percent", 0.0);
            double fee = amount * (feePercent / 100.0);
            finalAmount = amount - fee;
        }
        
        // Check balance limit
        double currentBalance = plugin.getEconomyManager().getBalance(player);
        double maxBalance = plugin.getConfig().getDouble("banking.max-balance", 1000000);
        
        if (currentBalance + finalAmount > maxBalance) {
            player.sendMessage(miniMessage.deserialize(
                "<red>Deposit would exceed maximum balance limit!"
            ));
            return false;
        }
        
        // Remove the item from hand and add to virtual balance
        goldCoins.setAmount(0);
        plugin.getEconomyManager().addBalance(player, finalAmount);
        
        // Send success message
        String message = plugin.getConfig().getString("messages.deposit-success", 
            "&aSuccessfully deposited &e{amount} {currency} &ato your bank account!");
        message = message.replace("{amount}", String.valueOf((int)finalAmount))
                       .replace("{currency}", plugin.getEconomyManager().getCurrencyNamePlural());
        player.sendMessage(miniMessage.deserialize(message));
        
        return true;
    }
    
    /**
     * Send a configured message to a player
     */
    private void sendMessage(Player player, String messageKey) {
        String message = plugin.getConfig().getString("messages." + messageKey, 
            "&cAn error occurred!");
        player.sendMessage(miniMessage.deserialize(message));
    }
}
