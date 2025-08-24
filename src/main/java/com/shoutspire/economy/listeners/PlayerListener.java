package com.shoutspire.economy.listeners;

import com.shoutspire.economy.ShoutSpireEconomy;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Handles player-related events for the economy system
 */
public class PlayerListener implements Listener {
    
    private final ShoutSpireEconomy plugin;
    
    public PlayerListener(ShoutSpireEconomy plugin) {
        this.plugin = plugin;
    }
    
    /**
     * Handle player join - initialize economy data and start balance display
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        
        // Initialize player economy data
        plugin.getEconomyManager().initializePlayer(player);
        
        // Start balance display
        plugin.getBalanceDisplayManager().updateDisplay(player);
    }
    
    /**
     * Handle player quit - cleanup display elements
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        
        // Remove balance display elements
        plugin.getBalanceDisplayManager().removeDisplay(player);
    }
    
    /**
     * Handle player interactions - quick deposit gold coins
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerInteract(PlayerInteractEvent event) {
        // Only handle main hand interactions
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        
        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        
        // Check if player is right-clicking with gold coins
        if (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            if (item != null && plugin.getGoldCoin().isGoldCoin(item)) {
                // Check if player has banking permission
                if (!player.hasPermission("shoutspire.economy.bank")) {
                    return;
                }
                
                // Check if player is sneaking (shift-right-click for quick deposit)
                if (player.isSneaking()) {
                    event.setCancelled(true);
                    
                    // Perform quick deposit
                    boolean success = plugin.getBankManager().quickDeposit(player, item);
                    
                    if (success) {
                        // Update inventory
                        player.updateInventory();
                    }
                }
            }
        }
    }
}
