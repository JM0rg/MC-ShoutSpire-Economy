package com.shoutspire.economy.items;

import com.shoutspire.economy.ShoutSpireEconomy;
import com.shoutspire.economy.utils.MessageUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * Represents a minter block item that can be placed and moved by players.
 * Uses persistent data to mark blocks as minters.
 * 
 * Enterprise Pattern: Item Factory + Persistent Data
 */
public class MinterItem {
    
    private final ShoutSpireEconomy plugin;
    private final MiniMessage miniMessage;
    private final NamespacedKey minterKey;
    private final NamespacedKey ownerKey;
    private final NamespacedKey minterIdKey;
    
    public MinterItem(ShoutSpireEconomy plugin) {
        this.plugin = plugin;
        this.miniMessage = MiniMessage.miniMessage();
        this.minterKey = new NamespacedKey(plugin, "is_minter");
        this.ownerKey = new NamespacedKey(plugin, "minter_owner");
        this.minterIdKey = new NamespacedKey(plugin, "minter_id");
    }
    
    /**
     * Create a new minter item for a player
     */
    public ItemStack createMinterItem(UUID ownerId) {
        // Get base material from config
        String materialName = plugin.getConfig().getString("minter.block-type", "ANVIL");
        Material baseMaterial;
        
        try {
            baseMaterial = Material.valueOf(materialName.toUpperCase());
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Invalid minter block type in config: " + materialName + ", using ANVIL");
            baseMaterial = Material.ANVIL;
        }
        
        ItemStack minterItem = new ItemStack(baseMaterial);
        ItemMeta meta = minterItem.getItemMeta();
        
        if (meta != null) {
            // Set display name
            String displayName = plugin.getConfig().getString("minter.display-name", "&6&lGold Minter");
            Component nameComponent = net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer
                .legacyAmpersand().deserialize(displayName);
            meta.displayName(nameComponent);
            
            // Set lore
            List<String> loreConfig = plugin.getConfig().getStringList("minter.lore");
            if (loreConfig.isEmpty()) {
                loreConfig = Arrays.asList(
                    "&7A specialized device for converting",
                    "&7gold ingots into precious coins.",
                    "",
                    "&ePlace this block and right-click",
                    "&ewith gold ingots to mint coins!",
                    "",
                    "&7Owner: &e{owner}"
                );
            }
            
            // Process lore and replace placeholders
            List<Component> loreComponents = loreConfig.stream()
                    .map(line -> line.replace("{owner}", getPlayerName(ownerId)))
                    .map(line -> (Component) net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer
                        .legacyAmpersand().deserialize(line))
                    .toList();
            meta.lore(loreComponents);
            
            // Add enchanted glow if configured
            if (plugin.getConfig().getBoolean("minter.enchanted-glow", true)) {
                meta.addEnchant(Enchantment.UNBREAKING, 1, true);
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            }
            
            // Add custom model data if configured
            int customModelData = plugin.getConfig().getInt("minter.custom-model-data", 0);
            if (customModelData > 0) {
                @SuppressWarnings("deprecation")
                Runnable setCustomModelData = () -> meta.setCustomModelData(customModelData);
                setCustomModelData.run();
            }
            
            // Mark as minter with persistent data
            meta.getPersistentDataContainer().set(minterKey, PersistentDataType.BOOLEAN, true);
            meta.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, ownerId.toString());
            meta.getPersistentDataContainer().set(minterIdKey, PersistentDataType.STRING, UUID.randomUUID().toString());
            
            minterItem.setItemMeta(meta);
        }
        
        return minterItem;
    }
    
    /**
     * Check if an ItemStack is a minter item
     */
    public boolean isMinterItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        
        ItemMeta meta = item.getItemMeta();
        return meta.getPersistentDataContainer().has(minterKey, PersistentDataType.BOOLEAN);
    }
    
    /**
     * Get the owner UUID from a minter item
     */
    public UUID getMinterOwner(ItemStack item) {
        if (!isMinterItem(item)) {
            return null;
        }
        
        ItemMeta meta = item.getItemMeta();
        String ownerString = meta.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
        
        if (ownerString != null) {
            try {
                return UUID.fromString(ownerString);
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Invalid owner UUID in minter item: " + ownerString);
            }
        }
        
        return null;
    }
    
    /**
     * Get the minter ID from a minter item
     */
    public String getMinterId(ItemStack item) {
        if (!isMinterItem(item)) {
            return null;
        }
        
        ItemMeta meta = item.getItemMeta();
        return meta.getPersistentDataContainer().get(minterIdKey, PersistentDataType.STRING);
    }
    
    /**
     * Check if a placed block is a minter by checking its item form
     */
    public boolean isPlacedMinterBlock(org.bukkit.block.Block block) {
        // For now, we'll need to track placed minters differently
        // This will be implemented when we add the placement tracking
        return false; // TODO: Implement placement tracking
    }
    
    /**
     * Get player name for display (with fallback)
     */
    private String getPlayerName(UUID playerId) {
        if (playerId == null) {
            return "Unknown";
        }
        
        org.bukkit.entity.Player player = plugin.getServer().getPlayer(playerId);
        if (player != null) {
            return player.getName();
        }
        
        // Try to get offline player name
        org.bukkit.OfflinePlayer offlinePlayer = plugin.getServer().getOfflinePlayer(playerId);
        String name = offlinePlayer.getName();
        return name != null ? name : "Unknown";
    }
}