package com.shoutspire.economy.items;

import com.shoutspire.economy.ShoutSpireEconomy;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a Gold Coin item in the economy system
 */
public class GoldCoin {
    
    private final ShoutSpireEconomy plugin;
    private final NamespacedKey goldCoinKey;
    private final MiniMessage miniMessage;
    
    public GoldCoin(ShoutSpireEconomy plugin) {
        this.plugin = plugin;
        this.goldCoinKey = new NamespacedKey(plugin, "gold_coin");
        this.miniMessage = MiniMessage.miniMessage();
    }
    
    /**
     * Creates a new gold coin ItemStack
     * @param amount The amount of gold coins to create
     * @return ItemStack representing gold coins
     */
    public ItemStack createGoldCoin(int amount) {
        // Get base item from config
        String baseItemName = plugin.getConfig().getString("gold-coin.base-item", "GOLD_NUGGET");
        Material baseMaterial;
        
        try {
            baseMaterial = Material.valueOf(baseItemName.toUpperCase());
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Invalid base item in config: " + baseItemName + ". Using GOLD_NUGGET instead.");
            baseMaterial = Material.GOLD_NUGGET;
        }
        
        ItemStack goldCoin = new ItemStack(baseMaterial, amount);
        ItemMeta meta = goldCoin.getItemMeta();
        
        if (meta != null) {
            // Set display name
            String displayName = plugin.getConfig().getString("gold-coin.display-name", "&6&lGold Coin");
            Component nameComponent = miniMessage.deserialize(displayName)
                    .decoration(TextDecoration.ITALIC, false);
            meta.displayName(nameComponent);
            
            // Set lore
            List<String> configLore = plugin.getConfig().getStringList("gold-coin.lore");
            List<Component> lore = new ArrayList<>();
            for (String line : configLore) {
                Component loreComponent = miniMessage.deserialize(line)
                        .decoration(TextDecoration.ITALIC, false);
                lore.add(loreComponent);
            }
            meta.lore(lore);
            
            // Set custom model data for texture pack support
            Object customModelDataConfig = plugin.getConfig().get("gold-coin.custom-model-data");
            if (customModelDataConfig != null) {
                if (customModelDataConfig instanceof String) {
                    // String-based custom model data (newer format using Paper's Data Component API)
                    String stringModelData = (String) customModelDataConfig;
                    if (!stringModelData.isEmpty()) {
                        // For now, use numeric fallback since Paper's Data Component API 
                        // may not be available in this version
                        plugin.getLogger().info("Using string-based custom model data: " + stringModelData);
                        int modelDataValue = Math.abs(stringModelData.hashCode());
                        @SuppressWarnings("deprecation")
                        Runnable setModelData = () -> meta.setCustomModelData(modelDataValue);
                        setModelData.run();
                    }
                } else if (customModelDataConfig instanceof Integer) {
                    // Numeric custom model data (legacy format)
                    int numericModelData = (Integer) customModelDataConfig;
                    if (numericModelData > 0) {
                        @SuppressWarnings("deprecation")
                        Runnable setModelData = () -> meta.setCustomModelData(numericModelData);
                        setModelData.run();
                    }
                }
            }
            
            // Add enchanted glow if configured
            boolean enchantedGlow = plugin.getConfig().getBoolean("gold-coin.enchanted-glow", false);
            if (enchantedGlow) {
                meta.addEnchant(Enchantment.UNBREAKING, 1, true);
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            }
            
            // Add persistent data to identify as gold coin
            meta.getPersistentDataContainer().set(goldCoinKey, PersistentDataType.BOOLEAN, true);
            
            // Hide all other flags for cleaner appearance
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            meta.addItemFlags(ItemFlag.HIDE_DESTROYS);
            meta.addItemFlags(ItemFlag.HIDE_PLACED_ON);
            
            goldCoin.setItemMeta(meta);
        }
        
        // Try to set string-based custom model data using ItemStack directly (Paper 1.21+)
        Object customModelDataConfig = plugin.getConfig().get("gold-coin.custom-model-data");
        if (customModelDataConfig instanceof String) {
            String stringModelData = (String) customModelDataConfig;
            if (!stringModelData.isEmpty()) {
                try {
                    // Try Paper's ItemStack data component API
                    io.papermc.paper.datacomponent.item.CustomModelData customModelData = 
                        io.papermc.paper.datacomponent.item.CustomModelData.customModelData()
                            .addString(stringModelData)
                            .build();
                    
                    goldCoin.setData(io.papermc.paper.datacomponent.DataComponentTypes.CUSTOM_MODEL_DATA, customModelData);
                    plugin.getLogger().info("Successfully set string-based custom model data on ItemStack: " + stringModelData);
                } catch (Exception e) {
                    plugin.getLogger().info("Paper Data Component API not available, using numeric hash approach");
                }
            }
        }
        
        return goldCoin;
    }
    
    /**
     * Creates a visual-only gold coin for effects (no name, lore, enchantments)
     * @param amount The amount of gold coins to create
     * @return ItemStack representing visual gold coins
     */
    public ItemStack createVisualGoldCoin(int amount) {
        // Get base item from config
        String baseItemName = plugin.getConfig().getString("gold-coin.base-item", "GOLD_NUGGET");
        Material baseMaterial;
        
        try {
            baseMaterial = Material.valueOf(baseItemName.toUpperCase());
        } catch (IllegalArgumentException e) {
            baseMaterial = Material.GOLD_NUGGET;
        }
        
        ItemStack visualCoin = new ItemStack(baseMaterial, amount);
        ItemMeta meta = visualCoin.getItemMeta();
        
        if (meta != null) {
            // Only set custom model data for visual effect - no name, lore, or enchantments
            Object customModelDataConfig = plugin.getConfig().get("gold-coin.custom-model-data");
            if (customModelDataConfig != null) {
                if (customModelDataConfig instanceof String) {
                    String stringModelData = (String) customModelDataConfig;
                    if (!stringModelData.isEmpty()) {
                        int modelDataValue = Math.abs(stringModelData.hashCode());
                        @SuppressWarnings("deprecation")
                        Runnable setModelData = () -> meta.setCustomModelData(modelDataValue);
                        setModelData.run();
                    }
                } else if (customModelDataConfig instanceof Integer) {
                    int numericModelData = (Integer) customModelDataConfig;
                    if (numericModelData > 0) {
                        @SuppressWarnings("deprecation")
                        Runnable setModelData = () -> meta.setCustomModelData(numericModelData);
                        setModelData.run();
                    }
                }
            }
            
            visualCoin.setItemMeta(meta);
        }
        
        // Try to set string-based custom model data using ItemStack directly (Paper 1.21+)
        Object customModelDataConfig = plugin.getConfig().get("gold-coin.custom-model-data");
        if (customModelDataConfig instanceof String) {
            String stringModelData = (String) customModelDataConfig;
            if (!stringModelData.isEmpty()) {
                try {
                    io.papermc.paper.datacomponent.item.CustomModelData customModelData = 
                        io.papermc.paper.datacomponent.item.CustomModelData.customModelData()
                            .addString(stringModelData)
                            .build();
                    
                    visualCoin.setData(io.papermc.paper.datacomponent.DataComponentTypes.CUSTOM_MODEL_DATA, customModelData);
                } catch (Exception e) {
                    // Silently fall back to numeric approach
                }
            }
        }
        
        return visualCoin;
    }
    
    /**
     * Checks if an ItemStack is a gold coin
     * @param item The ItemStack to check
     * @return true if the item is a gold coin
     */
    public boolean isGoldCoin(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        
        ItemMeta meta = item.getItemMeta();
        return meta.getPersistentDataContainer().has(goldCoinKey, PersistentDataType.BOOLEAN);
    }
    
    /**
     * Gets the value of gold coins in an ItemStack
     * @param item The ItemStack to check
     * @return The number of gold coins, or 0 if not a gold coin
     */
    public int getGoldCoinValue(ItemStack item) {
        if (!isGoldCoin(item)) {
            return 0;
        }
        return item.getAmount();
    }
    
    /**
     * Counts all gold coins in a player's inventory
     * @param inventory Array of ItemStacks representing inventory
     * @return Total number of gold coins
     */
    public int countGoldCoinsInInventory(ItemStack[] inventory) {
        int total = 0;
        for (ItemStack item : inventory) {
            if (isGoldCoin(item)) {
                total += item.getAmount();
            }
        }
        return total;
    }
    
    /**
     * Removes a specified amount of gold coins from inventory
     * @param inventory Array of ItemStacks representing inventory
     * @param amount Amount of gold coins to remove
     * @return true if successful, false if not enough coins
     */
    public boolean removeGoldCoinsFromInventory(ItemStack[] inventory, int amount) {
        // First check if there are enough coins
        if (countGoldCoinsInInventory(inventory) < amount) {
            return false;
        }
        
        int remaining = amount;
        for (int i = 0; i < inventory.length && remaining > 0; i++) {
            ItemStack item = inventory[i];
            if (isGoldCoin(item)) {
                int stackAmount = item.getAmount();
                if (stackAmount <= remaining) {
                    // Remove entire stack
                    inventory[i] = null;
                    remaining -= stackAmount;
                } else {
                    // Reduce stack size
                    item.setAmount(stackAmount - remaining);
                    remaining = 0;
                }
            }
        }
        
        return remaining == 0;
    }
    
    /**
     * Gets the NamespacedKey used to identify gold coins
     * @return The NamespacedKey for gold coins
     */
    public NamespacedKey getGoldCoinKey() {
        return goldCoinKey;
    }
}
