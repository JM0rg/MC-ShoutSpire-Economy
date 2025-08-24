package com.shoutspire.economy.managers;

import com.shoutspire.economy.ShoutSpireEconomy;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.persistence.PersistentDataType;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

/**
 * Manages placed minter blocks and their persistent data.
 * Tracks the relationship between placed blocks and their minter properties.
 * 
 * Enterprise Pattern: Manager + Data Persistence
 */
public class PlacedMinterManager {
    
    private final ShoutSpireEconomy plugin;
    private final NamespacedKey minterKey;
    private final NamespacedKey ownerKey;
    private final NamespacedKey minterIdKey;
    
    // In-memory cache of placed minters for fast lookup
    private final Map<Location, PlacedMinterData> placedMinters = new ConcurrentHashMap<>();
    
    public PlacedMinterManager(ShoutSpireEconomy plugin) {
        this.plugin = plugin;
        this.minterKey = new NamespacedKey(plugin, "is_minter");
        this.ownerKey = new NamespacedKey(plugin, "minter_owner");
        this.minterIdKey = new NamespacedKey(plugin, "minter_id");
    }
    
    /**
     * Load all placed minters from database into cache
     * Called during plugin startup
     */
    public void loadAllPlacedMinters() {
        Map<Location, com.shoutspire.economy.storage.DataManager.PlacedMinterData> dbMinters = 
            plugin.getDataManager().getAllPlacedMinters();
        
        placedMinters.clear();
        
        for (var entry : dbMinters.entrySet()) {
            Location location = entry.getKey();
            var dbData = entry.getValue();
            
            PlacedMinterData data = new PlacedMinterData(dbData.getOwnerUuid(), dbData.getMinterId());
            placedMinters.put(location, data);
        }
        
        plugin.getLogger().info("Loaded " + placedMinters.size() + " placed minters from database");
    }
    
    /**
     * Register a placed minter block
     */
    public void registerPlacedMinter(Location location, UUID ownerId, String minterId) {
        // Store in database first
        boolean success = plugin.getDataManager().addPlacedMinter(minterId, location, ownerId);
        if (!success) {
            plugin.getLogger().warning("Failed to register placed minter in database at " + location);
            return;
        }
        
        // Update in-memory cache
        PlacedMinterData data = new PlacedMinterData(ownerId, minterId);
        placedMinters.put(location.clone(), data);
        
        // Store in block's persistent data container as backup
        Block block = location.getBlock();
        if (block.getState() instanceof org.bukkit.block.TileState tileState) {
            tileState.getPersistentDataContainer().set(minterKey, PersistentDataType.BOOLEAN, true);
            tileState.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, ownerId.toString());
            tileState.getPersistentDataContainer().set(minterIdKey, PersistentDataType.STRING, minterId);
            tileState.update();
        }
        
        plugin.getLogger().info("Registered placed minter at " + location + " owned by " + ownerId + " (ID: " + minterId + ")");
    }
    
    /**
     * Unregister a placed minter block
     */
    public PlacedMinterData unregisterPlacedMinter(Location location) {
        PlacedMinterData data = placedMinters.remove(location);
        
        // Remove from database
        boolean success = plugin.getDataManager().removePlacedMinter(location);
        if (!success) {
            plugin.getLogger().warning("Failed to remove placed minter from database at " + location);
        }
        
        // Clear block's persistent data
        Block block = location.getBlock();
        if (block.getState() instanceof org.bukkit.block.TileState tileState) {
            tileState.getPersistentDataContainer().remove(minterKey);
            tileState.getPersistentDataContainer().remove(ownerKey);
            tileState.getPersistentDataContainer().remove(minterIdKey);
            tileState.update();
        }
        
        if (data != null) {
            plugin.getLogger().info("Unregistered placed minter at " + location + " (ID: " + data.getMinterId() + ")");
        }
        
        return data;
    }
    
    /**
     * Check if a block is a placed minter
     */
    public boolean isPlacedMinter(Location location) {
        // Check cache first
        if (placedMinters.containsKey(location)) {
            return true;
        }
        
        // Check database
        if (plugin.getDataManager().isPlacedMinter(location)) {
            // Load from database if not in cache
            var dbData = plugin.getDataManager().getPlacedMinter(location);
            if (dbData != null) {
                PlacedMinterData data = new PlacedMinterData(dbData.getOwnerUuid(), dbData.getMinterId());
                placedMinters.put(location.clone(), data);
                plugin.getLogger().info("Loaded minter data from database for " + location);
                return true;
            }
        }
        
        // Check block's persistent data as last resort fallback
        Block block = location.getBlock();
        if (block.getState() instanceof org.bukkit.block.TileState tileState) {
            boolean isMinter = tileState.getPersistentDataContainer().has(minterKey, PersistentDataType.BOOLEAN);
            
            // If found in block data but not in database, this is likely orphaned data
            if (isMinter) {
                plugin.getLogger().warning("Found orphaned minter block data at " + location + " - cleaning up");
                tileState.getPersistentDataContainer().remove(minterKey);
                tileState.getPersistentDataContainer().remove(ownerKey);
                tileState.getPersistentDataContainer().remove(minterIdKey);
                tileState.update();
            }
        }
        
        return false;
    }
    
    /**
     * Get placed minter data
     */
    public PlacedMinterData getPlacedMinterData(Location location) {
        PlacedMinterData data = placedMinters.get(location);
        
        // If not in cache, try to load from block data
        if (data == null && isPlacedMinter(location)) {
            data = placedMinters.get(location); // Should be loaded by isPlacedMinter call
        }
        
        return data;
    }
    
    /**
     * Get all placed minter locations
     */
    public Map<Location, PlacedMinterData> getAllPlacedMinters() {
        return new ConcurrentHashMap<>(placedMinters);
    }
    
    /**
     * Clear all placed minter data (for cleanup)
     */
    public void clearAll() {
        placedMinters.clear();
    }
    
    /**
     * Data class for placed minter information
     */
    public static class PlacedMinterData {
        private final UUID ownerId;
        private final String minterId;
        
        public PlacedMinterData(UUID ownerId, String minterId) {
            this.ownerId = ownerId;
            this.minterId = minterId;
        }
        
        public UUID getOwnerId() {
            return ownerId;
        }
        
        public String getMinterId() {
            return minterId;
        }
        
        @Override
        public String toString() {
            return "PlacedMinterData{ownerId=" + ownerId + ", minterId='" + minterId + "'}";
        }
    }
}
