package com.shoutspire.economy.managers;

import com.shoutspire.economy.ShoutSpireEconomy;
import com.shoutspire.economy.utils.MessageUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.Map;

/**
 * Manages minter locations and gold conversion operations
 */
public class MinterManager {
    
    private final ShoutSpireEconomy plugin;
    private final MiniMessage miniMessage;
    private final NamespacedKey minterKey;
    
    public MinterManager(ShoutSpireEconomy plugin) {
        this.plugin = plugin;
        this.miniMessage = MiniMessage.miniMessage();
        this.minterKey = new NamespacedKey(plugin, "minter");
    }
    
    // Legacy minter registration methods removed - now handled by PlacedMinterManager
    
    /**
     * Convert one gold ingot from the held item stack to virtual balance
     */
    public boolean convertGoldToCoins(Player player, Location minterLocation) {
        plugin.getLogger().info("Converting gold for player " + player.getName() + " at minter " + minterLocation);
        
        // Get the held item stack
        ItemStack heldItem = player.getInventory().getItemInMainHand();
        if (heldItem == null || heldItem.getType() != Material.GOLD_INGOT) {
            // Try off-hand if main hand doesn't have gold ingot
            heldItem = player.getInventory().getItemInOffHand();
            if (heldItem == null || heldItem.getType() != Material.GOLD_INGOT) {
                MessageUtil.sendMessage(player, plugin.getConfig(), "messages.no-gold-items", 
                    "&cYou must be holding gold ingots to use the minter!");
                return false;
            }
        }
        
        // Get minter data for processing configuration
        var minterData = plugin.getDataManager().getPlacedMinter(minterLocation);
        
        // Process the entire held stack
        int ingotsToProcess = heldItem.getAmount();
        int baseCoinsPerIngot = plugin.getConfig().getInt("minter.conversion.coins-per-ingot", 10);
        
        // Apply minter-specific output rate if available
        int coinsPerIngot = minterData != null ? minterData.getOutputRate() : baseCoinsPerIngot;
        
        // Calculate base coins
        int baseCoins = ingotsToProcess * coinsPerIngot;
        
        // Apply processing fee if configured
        double processingFee = minterData != null ? minterData.getProcessingFee() : 0.0;
        int coinsAfterFee = (int) Math.floor(baseCoins * (1.0 - processingFee / 100.0));
        
        // Apply perfect mint chance if configured
        boolean perfectMint = false;
        if (minterData != null && minterData.getPerfectionRate() > 0) {
            double perfectChance = minterData.getPerfectionRate() / 100.0;
            perfectMint = Math.random() < perfectChance;
        }
        
        int finalCoins = perfectMint ? coinsAfterFee * 2 : coinsAfterFee;
        
        plugin.getLogger().info("Converting " + ingotsToProcess + " ingots: base=" + baseCoins + 
                              ", fee=" + processingFee + "%, afterFee=" + coinsAfterFee + 
                              ", perfect=" + perfectMint + ", final=" + finalCoins);
        
        // Remove the entire held stack
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        ItemStack offHand = player.getInventory().getItemInOffHand();
        
        if (mainHand != null && mainHand.getType() == Material.GOLD_INGOT) {
            player.getInventory().setItemInMainHand(null);
        } else if (offHand != null && offHand.getType() == Material.GOLD_INGOT) {
            player.getInventory().setItemInOffHand(null);
        }
        
        // Add coins to virtual balance
        plugin.getEconomyManager().addBalance(player.getUniqueId(), finalCoins);
        
        // Update minter usage timestamp
        if (minterData != null) {
            plugin.getDataManager().updateMinterUsage(minterData.getMinterId());
        }
        
        // Send success message with detailed info
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("ingots", String.valueOf(ingotsToProcess));
        placeholders.put("coins", String.valueOf(finalCoins));
        placeholders.put("base_coins", String.valueOf(baseCoins));
        placeholders.put("fee", String.valueOf(processingFee));
        placeholders.put("output_rate", String.valueOf(coinsPerIngot));
        placeholders.put("ingot_text", ingotsToProcess == 1 ? "ingot" : "ingots");
        
        // Send perfect mint message first if applicable
        if (perfectMint) {
            String perfectMessage = MessageUtil.translateColors("&6&l✦ PERFECT MINT! &6Output doubled!");
            player.sendMessage(perfectMessage);
        }
        
        if (processingFee > 0) {
            // Detailed message with fee info
            String ingotText = ingotsToProcess == 1 ? "gold ingot" : "gold ingots";
            StringBuilder message = new StringBuilder("&aConverted &e{ingots} " + ingotText + " &ato &e{coins} gold coins&a!");
            message.append("\n&7Processing fee: &c{fee}%&7 (Base: &e{base_coins}&7 coins)");
            
            // Send the dynamically built message directly (not from config)
            String finalMessage = message.toString();
            // Replace placeholders manually
            finalMessage = finalMessage.replace("{ingots}", String.valueOf(ingotsToProcess));
            finalMessage = finalMessage.replace("{coins}", String.valueOf(finalCoins));
            finalMessage = finalMessage.replace("{base_coins}", String.valueOf(baseCoins));
            finalMessage = finalMessage.replace("{fee}", String.valueOf(processingFee));
            finalMessage = finalMessage.replace("{output_rate}", String.valueOf(coinsPerIngot));
            
            // Apply color codes and send
            finalMessage = MessageUtil.translateColors(finalMessage);
            player.sendMessage(finalMessage);
        } else {
            // Simple message
            MessageUtil.sendMessage(player, plugin.getConfig(), "messages.gold-converted", 
                "&aConverted &e{ingots} gold {ingot_text} &ato &e{coins} gold coins&a!", placeholders);
        }
        
        // Play sound effect and visual effects
        playMinterSound(player);
        playMinterVisualEffect(player, minterLocation, finalCoins);
        
        plugin.getLogger().info("Successfully converted " + ingotsToProcess + " gold ingot for " + player.getName() + " - Added " + finalCoins + " coins to balance");
        
        return true;
    }
    
    /**
     * Convert all gold ingots in player's inventory to coins (shift-click behavior)
     */
    public boolean convertAllGoldToCoins(Player player, Location minterLocation) {
        // Count all gold ingots in inventory
        int totalIngots = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == Material.GOLD_INGOT) {
                totalIngots += item.getAmount();
            }
        }
        
        if (totalIngots == 0) {
            MessageUtil.sendMessage(player, plugin.getConfig(), "messages.no-gold-items", 
                "&cYou don't have any gold ingots to convert!");
            return false;
        }
        
        // Get minter data for processing configuration
        var minterData = plugin.getDataManager().getPlacedMinter(minterLocation);
        
        int baseCoinsPerIngot = plugin.getConfig().getInt("minter.conversion.coins-per-ingot", 10);
        int coinsPerIngot = minterData != null ? minterData.getOutputRate() : baseCoinsPerIngot;
        int baseCoins = totalIngots * coinsPerIngot;
        
        // Apply processing fee if configured
        double processingFee = minterData != null ? minterData.getProcessingFee() : 0.0;
        int coinsAfterFee = (int) Math.floor(baseCoins * (1.0 - processingFee / 100.0));
        
        // Apply perfect mint chance if configured
        boolean perfectMint = false;
        if (minterData != null && minterData.getPerfectionRate() > 0) {
            double perfectChance = minterData.getPerfectionRate() / 100.0;
            perfectMint = Math.random() < perfectChance;
        }
        
        int finalCoins = perfectMint ? coinsAfterFee * 2 : coinsAfterFee;
        
        plugin.getLogger().info("Converting ALL " + totalIngots + " ingots: base=" + baseCoins + 
                              ", fee=" + processingFee + "%, afterFee=" + coinsAfterFee + 
                              ", perfect=" + perfectMint + ", final=" + finalCoins);
        
        // Remove all gold ingots from inventory
        for (int i = 0; i < player.getInventory().getSize(); i++) {
            ItemStack item = player.getInventory().getItem(i);
            if (item != null && item.getType() == Material.GOLD_INGOT) {
                player.getInventory().setItem(i, null);
            }
        }
        
        // Add coins to virtual balance
        plugin.getEconomyManager().addBalance(player.getUniqueId(), finalCoins);
        
        // Update minter usage timestamp
        if (minterData != null) {
            plugin.getDataManager().updateMinterUsage(minterData.getMinterId());
        }
        
        // Send perfect mint message first if applicable
        if (perfectMint) {
            String perfectMessage = MessageUtil.translateColors("&6&l✦ PERFECT MINT! &6Output doubled!");
            player.sendMessage(perfectMessage);
        }
        
        // Send success message
        String ingotText = totalIngots == 1 ? "gold ingot" : "gold ingots";
        StringBuilder message = new StringBuilder("&aConverted &e" + totalIngots + " " + ingotText + " &afrom your entire inventory to &e" + finalCoins + " gold coins&a!");
        
        if (processingFee > 0) {
            message.append("\n&7Processing fee: &c").append(processingFee).append("%&7 (Base: &e").append(baseCoins).append("&7 coins)");
        }
        
        // Apply color codes and send
        String finalMessage = MessageUtil.translateColors(message.toString());
        player.sendMessage(finalMessage);
        
        // Play sound effect and visual effects
        playMinterSound(player);
        playMinterVisualEffect(player, minterLocation, finalCoins);
        
        return true;
    }
    
    /**
     * Remove specific amount of gold items from player's inventory
     */
    private void removeGoldFromInventory(Player player, Material goldType, int amountToRemove) {
        if (amountToRemove <= 0) return;
        
        int remaining = amountToRemove;
        
        for (int i = 0; i < player.getInventory().getSize() && remaining > 0; i++) {
            ItemStack item = player.getInventory().getItem(i);
            if (item != null && item.getType() == goldType) {
                int itemAmount = item.getAmount();
                
                if (itemAmount <= remaining) {
                    // Remove entire stack
                    player.getInventory().setItem(i, null);
                    remaining -= itemAmount;
                } else {
                    // Reduce stack size
                    item.setAmount(itemAmount - remaining);
                    remaining = 0;
                }
            }
        }
        
        plugin.getLogger().info("Removed " + (amountToRemove - remaining) + " " + goldType + " from inventory");
    }
    
    /**
     * Check if player is holding gold items
     */
    public boolean isHoldingGold(Player player) {
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        ItemStack offHand = player.getInventory().getItemInOffHand();
        
        return isGoldItem(mainHand) || isGoldItem(offHand);
    }
    
    /**
     * Check if an item is a gold ingot (nuggets no longer supported)
     */
    private boolean isGoldItem(ItemStack item) {
        return item != null && item.getType() == Material.GOLD_INGOT;
    }
    
    /**
     * Count total gold ingots in player's inventory
     */
    private int countGoldIngotsInInventory(Player player) {
        int totalIngots = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == Material.GOLD_INGOT) {
                totalIngots += item.getAmount();
            }
        }
        return totalIngots;
    }
    
    /**
     * Play minter sound effect for the player
     */
    private void playMinterSound(Player player) {
        String soundName = plugin.getConfig().getString("minter.conversion.sound", "BLOCK_ANVIL_USE");
        try {
            @SuppressWarnings("deprecation")
            org.bukkit.Sound sound = org.bukkit.Sound.valueOf(soundName);
            player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Invalid sound name in config: " + soundName);
        }
    }
    
    /**
     * Play visual effect when minting coins - spawns animated gold coins
     */
    private void playMinterVisualEffect(Player player, Location minterLocation, int coinsProduced) {
        // Check if visual effects are enabled
        if (!plugin.getConfig().getBoolean("minter.conversion.visual-effects.enabled", true)) {
            return;
        }
        
        // Get the world
        org.bukkit.World world = minterLocation.getWorld();
        if (world == null) return;
        
        // Calculate number of visual coins to spawn
        int maxCoins = plugin.getConfig().getInt("minter.conversion.visual-effects.max-coins", 10);
        int visualCoins = Math.min(coinsProduced / 5, maxCoins); // 1 visual coin per 5 actual coins
        if (visualCoins < 1) visualCoins = 1; // Always spawn at least 1
        
        // Create visual-only gold coin items for effect (no name, lore, enchantments)
        ItemStack visualCoin = plugin.getGoldCoin().createVisualGoldCoin(1);
        
        // Spawn coins with random trajectories from the minter
        for (int i = 0; i < visualCoins; i++) {
            // Calculate spawn location slightly above the minter
            Location spawnLoc = minterLocation.clone().add(0.5, 1.2, 0.5);
            
            // Add some random offset
            spawnLoc.add(
                (Math.random() - 0.5) * 0.3, // X offset
                Math.random() * 0.2,         // Y offset  
                (Math.random() - 0.5) * 0.3  // Z offset
            );
            
            // Spawn the item entity
            org.bukkit.entity.Item coinEntity = world.dropItem(spawnLoc, visualCoin);
            
            // Make it unpickable and temporary
            coinEntity.setPickupDelay(Integer.MAX_VALUE); // Cannot be picked up
            coinEntity.setCanMobPickup(false);
            coinEntity.setCanPlayerPickup(false);
            
            // Add some random velocity for a nice effect
            org.bukkit.util.Vector velocity = new org.bukkit.util.Vector(
                (Math.random() - 0.5) * 0.4, // X velocity
                Math.random() * 0.3 + 0.1,   // Y velocity (upward)
                (Math.random() - 0.5) * 0.4  // Z velocity
            );
            coinEntity.setVelocity(velocity);
            
            // Schedule removal after 2 seconds (40 ticks)
            final org.bukkit.entity.Item finalCoinEntity = coinEntity;
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                if (finalCoinEntity.isValid()) {
                    finalCoinEntity.remove();
                }
            }, 40L);
        }
        
        // Add some particle effects
        world.spawnParticle(
            org.bukkit.Particle.CRIT,           // Critical hit particles (golden)
            minterLocation.clone().add(0.5, 1.0, 0.5), // Location
            15,                                  // Count
            0.3, 0.2, 0.3,                     // Spread (X, Y, Z)
            0.1                                 // Speed
        );
        
        // Add some extra golden particles
        world.spawnParticle(
            org.bukkit.Particle.ENCHANT,        // Golden enchant particles
            minterLocation.clone().add(0.5, 1.0, 0.5), // Location
            8,                                   // Count
            0.4, 0.3, 0.4,                     // Spread (X, Y, Z)
            0.05                                // Speed
        );
    }
}
