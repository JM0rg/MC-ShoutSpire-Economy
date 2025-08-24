package com.shoutspire.economy.listeners;

import com.shoutspire.economy.ShoutSpireEconomy;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Handles banking-related events
 */
public class BankListener implements Listener {
    
    private final ShoutSpireEconomy plugin;
    
    public BankListener(ShoutSpireEconomy plugin) {
        this.plugin = plugin;
    }
    
    /**
     * Handle player death - prevent gold coins from dropping if configured
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        
        // Check if we should auto-deposit gold coins on death to prevent loss
        boolean autoDepositOnDeath = plugin.getConfig().getBoolean("banking.auto-deposit-on-death", true);
        
        if (autoDepositOnDeath) {
            List<ItemStack> drops = event.getDrops();
            List<ItemStack> goldCoinsToDeposit = new ArrayList<>();
            
            // Find all gold coins in drops
            Iterator<ItemStack> iterator = drops.iterator();
            while (iterator.hasNext()) {
                ItemStack item = iterator.next();
                if (plugin.getGoldCoin().isGoldCoin(item)) {
                    goldCoinsToDeposit.add(item);
                    iterator.remove(); // Remove from drops
                }
            }
            
            // Deposit the gold coins to virtual balance
            int totalCoins = 0;
            for (ItemStack goldCoinStack : goldCoinsToDeposit) {
                totalCoins += goldCoinStack.getAmount();
            }
            
            if (totalCoins > 0) {
                // Calculate final amount after fees
                double finalAmount = totalCoins;
                boolean feesEnabled = plugin.getConfig().getBoolean("banking.transaction-fees.enabled", false);
                if (feesEnabled) {
                    double feePercent = plugin.getConfig().getDouble("banking.transaction-fees.deposit-fee-percent", 0.0);
                    double fee = totalCoins * (feePercent / 100.0);
                    finalAmount = totalCoins - fee;
                }
                
                // Check balance limit
                double currentBalance = plugin.getEconomyManager().getBalance(player);
                double maxBalance = plugin.getConfig().getDouble("banking.max-balance", 1000000);
                
                if (currentBalance + finalAmount <= maxBalance) {
                    // Add to virtual balance
                    plugin.getEconomyManager().addBalance(player, finalAmount);
                    
                                // Send message about auto-deposit
            String messageTemplate = plugin.getConfig().getString("messages.auto-deposit-death", 
                "&eYour &6{amount} Gold Coins &ewere automatically deposited to your bank account upon death!");
            final String message = messageTemplate.replace("{amount}", String.valueOf((int)finalAmount));
            
            // Schedule message for when player respawns
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                if (player.isOnline()) {
                    player.sendMessage(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize(message));
                }
            }, 20L); // 1 second delay
                } else {
                    // Can't deposit due to balance limit, drop coins normally
                    for (ItemStack goldCoinStack : goldCoinsToDeposit) {
                        drops.add(goldCoinStack);
                    }
                }
            }
        }
    }
}
