package com.shoutspire.economy.listeners;

import com.shoutspire.economy.ShoutSpireEconomy;
import com.shoutspire.economy.managers.PlacedMinterManager;
import com.shoutspire.economy.utils.MessageUtil;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Handles minter-related events for the new item-based system
 */
public class MinterListener implements Listener {
    
    private final ShoutSpireEconomy plugin;
    private final MiniMessage miniMessage;
    
    public MinterListener(ShoutSpireEconomy plugin) {
        this.plugin = plugin;
        this.miniMessage = MiniMessage.miniMessage();
    }
    
    /**
     * Handle block placement to track minter items
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (event.isCancelled()) {
            return;
        }
        
        Player player = event.getPlayer();
        ItemStack itemInHand = event.getItemInHand();
        
        // Check if the placed item is a minter item
        if (plugin.getMinterItem().isMinterItem(itemInHand)) {
            Location location = event.getBlock().getLocation();
            UUID ownerId = plugin.getMinterItem().getMinterOwner(itemInHand);
            String minterId = plugin.getMinterItem().getMinterId(itemInHand);
            
            if (ownerId != null && minterId != null) {
                // Register the placed minter
                plugin.getPlacedMinterManager().registerPlacedMinter(location, ownerId, minterId);
                
                MessageUtil.sendMessage(player, plugin.getConfig(), "messages.minter-placed", 
                    "&aGold Minter placed successfully! Right-click with gold ingots to mint coins.");
                
                plugin.getLogger().info("Player " + player.getName() + " placed minter at " + location);
            }
        }
    }
    
    /**
     * Handle player interactions with placed minter blocks
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        
        Block clickedBlock = event.getClickedBlock();
        if (clickedBlock == null) {
            return;
        }
        
        Location location = clickedBlock.getLocation();
        Player player = event.getPlayer();
        
        // Check if this is a placed minter block
        if (!plugin.getPlacedMinterManager().isPlacedMinter(location)) {
            return;
        }
        
        plugin.getLogger().info("Player " + player.getName() + " interacted with placed minter at " + location);
        
        // Always cancel the event to prevent GUI opening for minter blocks
        event.setCancelled(true);
        
        // Get minter data for ownership info
        PlacedMinterManager.PlacedMinterData minterData = plugin.getPlacedMinterManager().getPlacedMinterData(location);
        
        // Check if player is shift-clicking
        boolean isShiftClick = player.isSneaking();
        boolean isHoldingGold = plugin.getMinterManager().isHoldingGold(player);
        
        // EXPLICIT LOGIC: Handle all four cases separately
        if (isShiftClick && isHoldingGold) {
            // Case 1: Shift-click WITH gold = ONLY process entire inventory
            if (minterData != null && !canUseMinter(player, minterData)) {
                showMinterAccessDenied(player, minterData);
                return;
            }
            plugin.getMinterManager().convertAllGoldToCoins(player, location);
            return; // IMPORTANT: Return immediately, don't do anything else
        }
        
        if (isShiftClick && !isHoldingGold) {
            // Case 2: Shift-click WITHOUT gold = ONLY show stats
            if (minterData != null) {
                showMinterStats(player, minterData, location);
            } else {
                MessageUtil.sendMessage(player, plugin.getConfig(), "messages.must-hold-gold", 
                    "&cYou must be holding gold ingots to use the minter!");
            }
            return; // IMPORTANT: Return immediately, don't do anything else
        }
        
        if (!isShiftClick && isHoldingGold) {
            // Case 3: Regular click WITH gold = process held stack only
            if (minterData != null && !canUseMinter(player, minterData)) {
                showMinterAccessDenied(player, minterData);
                return;
            }
            plugin.getMinterManager().convertGoldToCoins(player, location);
            return; // IMPORTANT: Return immediately, don't do anything else
        }
        
        if (!isShiftClick && !isHoldingGold) {
            // Case 4: Regular click WITHOUT gold = show basic info
            if (minterData != null) {
                showMinterInfo(player, minterData);
            } else {
                // Get the item they're holding to show in the message
                ItemStack heldItem = player.getInventory().getItemInMainHand();
                String itemName = getItemDisplayName(heldItem);
                
                if (heldItem == null || heldItem.getType() == Material.AIR) {
                    MessageUtil.sendMessage(player, plugin.getConfig(), "messages.must-hold-gold", 
                        "&cYou must be holding gold ingots to use the minter!");
                } else {
                    // Show specific message about what they're holding
                    Map<String, String> placeholders = new HashMap<>();
                    placeholders.put("item", itemName);
                    
                    MessageUtil.sendMessage(player, plugin.getConfig(), "messages.cannot-mint-item", 
                        "&cYou cannot mint {item}! Gold ingots only.", placeholders);
                }
            }
            return; // IMPORTANT: Return immediately, don't do anything else
        }
    }
    
    /**
     * Handle block break events to return minter items
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onBlockBreak(BlockBreakEvent event) {
        // Don't process if event is cancelled
        if (event.isCancelled()) {
            return;
        }
        
        Block block = event.getBlock();
        Location location = block.getLocation();
        
        // Check if this block is a placed minter
        PlacedMinterManager.PlacedMinterData minterData = plugin.getPlacedMinterManager().getPlacedMinterData(location);
        if (minterData != null) {
            Player player = event.getPlayer();
            
            // Check if player can break this minter
            if (!canBreakMinter(player, minterData)) {
                event.setCancelled(true);
                showMinterBreakDenied(player, minterData);
                return;
            }
            
            plugin.getLogger().info("Placed minter at " + location + " was broken by " + player.getName());
            
            // Unregister the placed minter
            plugin.getPlacedMinterManager().unregisterPlacedMinter(location);
            
            // Create minter item to return
            ItemStack minterItem = plugin.getMinterItem().createMinterItem(minterData.getOwnerId());
            
            // Cancel the normal drop and drop the minter item instead
            event.setDropItems(false);
            
            // Drop the minter item at the block location
            block.getWorld().dropItemNaturally(location, minterItem);
            
            MessageUtil.sendMessage(player, plugin.getConfig(), "messages.minter-broken", 
                "&aMinter broken! The minter item has been dropped.");
            
            plugin.getLogger().info("Returned minter item for broken minter at " + location);
        }
    }
    
    /**
     * Get a user-friendly display name for an item
     */
    private String getItemDisplayName(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return "Empty Hand";
        }
        
        // Convert material name to readable format
        String materialName = item.getType().name();
        String[] words = materialName.toLowerCase().split("_");
        StringBuilder displayName = new StringBuilder();
        
        for (String word : words) {
            if (displayName.length() > 0) {
                displayName.append(" ");
            }
            // Capitalize first letter
            displayName.append(Character.toUpperCase(word.charAt(0)))
                      .append(word.substring(1));
        }
        
        return displayName.toString();
    }
    
    /**
     * Show detailed minter statistics to the player (shift-click behavior)
     */
    private void showMinterStats(Player player, PlacedMinterManager.PlacedMinterData minterData, Location location) {
        // Get full minter data from database
        var fullMinterData = plugin.getDataManager().getPlacedMinter(location);
        if (fullMinterData == null) {
            MessageUtil.sendMessage(player, plugin.getConfig(), "messages.must-hold-gold", 
                "&cMinter data not found!");
            return;
        }
        
        // Get owner name
        String ownerName = getPlayerName(fullMinterData.getOwnerUuid());
        boolean isOwner = player.getUniqueId().equals(fullMinterData.getOwnerUuid());
        boolean canViewPrivate = isOwner || player.hasPermission("shoutspire.minter.admin");
        
        // Build stats message
        StringBuilder stats = new StringBuilder();
        stats.append("&6&l=== Minter Statistics ===\n");
        stats.append("&7Owner: &e").append(ownerName).append("\n");
        stats.append("&7Output Rate: &e").append(fullMinterData.getOutputRate()).append(" coins per ingot\n");
        stats.append("&7Processing Fee: &c").append(fullMinterData.getProcessingFee()).append("%\n");
        stats.append("&7Perfection Rate: &6").append(fullMinterData.getPerfectionRate()).append("%\n");
        
        if (canViewPrivate) {
            stats.append("&7Created: &e").append(formatTimestamp(fullMinterData.getCreatedAt())).append("\n");
            if (fullMinterData.getLastUsed() > 0) {
                stats.append("&7Last Used: &e").append(formatTimestamp(fullMinterData.getLastUsed()));
            } else {
                stats.append("&7Last Used: &7Never");
            }
        }
        
        // Apply color code translation and send
        String finalStats = com.shoutspire.economy.utils.MessageUtil.translateColors(stats.toString());
        player.sendMessage(finalStats);
    }
    
    /**
     * Get player name from UUID
     */
    private String getPlayerName(UUID uuid) {
        if (uuid == null) return "Unknown";
        
        // Try to get online player first
        Player player = plugin.getServer().getPlayer(uuid);
        if (player != null) {
            return player.getName();
        }
        
        // Try to get offline player
        var offlinePlayer = plugin.getServer().getOfflinePlayer(uuid);
        String name = offlinePlayer.getName();
        return name != null ? name : "Unknown";
    }
    
    /**
     * Format timestamp for display
     */
    private String formatTimestamp(long timestamp) {
        if (timestamp <= 0) return "Never";
        
        java.time.Instant instant = java.time.Instant.ofEpochMilli(timestamp);
        java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter
            .ofPattern("MMM dd, yyyy HH:mm")
            .withZone(java.time.ZoneId.systemDefault());
        
        return formatter.format(instant);
    }
    
    /**
     * Show minter information to the player
     */
    private void showMinterInfo(Player player, PlacedMinterManager.PlacedMinterData minterData) {
        String ownerName = getPlayerName(minterData.getOwnerId());
        boolean isOwner = player.getUniqueId().equals(minterData.getOwnerId());
        
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("owner", ownerName);
        placeholders.put("minter_id", minterData.getMinterId().substring(0, 8)); // Show first 8 chars of ID
        
        if (isOwner) {
            MessageUtil.sendMessage(player, plugin.getConfig(), "messages.minter-info-owner", 
                "&6&lYour Gold Minter\n&7ID: &e{minter_id}\n&7Right-click with gold ingots to mint coins!", placeholders);
        } else {
            MessageUtil.sendMessage(player, plugin.getConfig(), "messages.minter-info-public", 
                "&6&lGold Minter\n&7Owner: &e{owner}\n&7ID: &e{minter_id}\n&7Right-click with gold ingots to mint coins!", placeholders);
        }
    }
    
    /**
     * Check if a player can use a minter
     */
    private boolean canUseMinter(Player player, PlacedMinterManager.PlacedMinterData minterData) {
        // Owner can always use their minter
        if (player.getUniqueId().equals(minterData.getOwnerId())) {
            return true;
        }
        
        // Check if minter is set to public access
        boolean allowPublicAccess = plugin.getConfig().getBoolean("minter.allow-public-access", true);
        if (allowPublicAccess) {
            return true;
        }
        
        // Check if player has admin permission to use any minter
        if (player.hasPermission("shoutspire.minter.use.any")) {
            return true;
        }
        
        return false;
    }
    
    /**
     * Show access denied message
     */
    private void showMinterAccessDenied(Player player, PlacedMinterManager.PlacedMinterData minterData) {
        String ownerName = getPlayerName(minterData.getOwnerId());
        
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("owner", ownerName);
        
        MessageUtil.sendMessage(player, plugin.getConfig(), "messages.minter-access-denied", 
            "&cThis minter belongs to &e{owner}&c. You don't have permission to use it!", placeholders);
    }
    

    
    /**
     * Check if a player can break a minter
     */
    private boolean canBreakMinter(Player player, PlacedMinterManager.PlacedMinterData minterData) {
        // Owner can always break their minter
        if (player.getUniqueId().equals(minterData.getOwnerId())) {
            return true;
        }
        
        // Check if player has admin permission to break any minter
        if (player.hasPermission("shoutspire.minter.break.any")) {
            return true;
        }
        
        // Check if breaking others' minters is allowed
        boolean allowBreakOthers = plugin.getConfig().getBoolean("minter.allow-break-others", false);
        return allowBreakOthers;
    }
    
    /**
     * Show minter break denied message
     */
    private void showMinterBreakDenied(Player player, PlacedMinterManager.PlacedMinterData minterData) {
        String ownerName = getPlayerName(minterData.getOwnerId());
        
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("owner", ownerName);
        
        MessageUtil.sendMessage(player, plugin.getConfig(), "messages.minter-break-denied", 
            "&cYou cannot break &e{owner}'s&c minter! Only the owner can break it.", placeholders);
    }
}