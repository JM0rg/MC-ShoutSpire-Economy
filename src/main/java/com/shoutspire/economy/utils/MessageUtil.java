package com.shoutspire.economy.utils;

import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.Map;

/**
 * Utility class for handling message formatting and sending
 */
public class MessageUtil {
    
    /**
     * Get a message from config, replace placeholders, translate colors, and return the formatted string
     * 
     * @param config The plugin configuration
     * @param key The message key in config
     * @param defaultMessage Default message if key not found
     * @param placeholders Map of placeholder replacements (key -> value)
     * @return Formatted message with colors translated
     */
    public static String formatMessage(FileConfiguration config, String key, String defaultMessage, Map<String, String> placeholders) {
        String message = config.getString(key, defaultMessage);
        
        // Replace placeholders
        if (placeholders != null) {
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                message = message.replace("{" + entry.getKey() + "}", entry.getValue());
            }
        }
        
        // Translate color codes using Adventure API
        Component component = LegacyComponentSerializer.legacyAmpersand().deserialize(message);
        return LegacyComponentSerializer.legacySection().serialize(component);
    }
    
    /**
     * Get a message from config, replace placeholders, translate colors, and return the formatted string
     * 
     * @param config The plugin configuration
     * @param key The message key in config
     * @param defaultMessage Default message if key not found
     * @return Formatted message with colors translated
     */
    public static String formatMessage(FileConfiguration config, String key, String defaultMessage) {
        return formatMessage(config, key, defaultMessage, null);
    }
    
    /**
     * Send a formatted message to a command sender
     * 
     * @param sender The command sender
     * @param config The plugin configuration
     * @param key The message key in config
     * @param defaultMessage Default message if key not found
     * @param placeholders Map of placeholder replacements (key -> value)
     */
    public static void sendMessage(CommandSender sender, FileConfiguration config, String key, String defaultMessage, Map<String, String> placeholders) {
        String message = formatMessage(config, key, defaultMessage, placeholders);
        sender.sendMessage(message);
    }
    
    /**
     * Send a formatted message to a command sender
     * 
     * @param sender The command sender
     * @param config The plugin configuration
     * @param key The message key in config
     * @param defaultMessage Default message if key not found
     */
    public static void sendMessage(CommandSender sender, FileConfiguration config, String key, String defaultMessage) {
        sendMessage(sender, config, key, defaultMessage, null);
    }
    
    /**
     * Send a formatted message to a player's action bar
     * 
     * @param player The player
     * @param config The plugin configuration
     * @param key The message key in config
     * @param defaultMessage Default message if key not found
     * @param placeholders Map of placeholder replacements (key -> value)
     */
    public static void sendActionBar(Player player, FileConfiguration config, String key, String defaultMessage, Map<String, String> placeholders) {
        String message = config.getString(key, defaultMessage);
        
        // Replace placeholders
        if (placeholders != null) {
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                message = message.replace("{" + entry.getKey() + "}", entry.getValue());
            }
        }
        
        // Use Adventure API for action bar
        Component component = LegacyComponentSerializer.legacyAmpersand().deserialize(message);
        player.sendActionBar(component);
    }
    
    /**
     * Send a formatted message to a player's action bar
     * 
     * @param player The player
     * @param config The plugin configuration
     * @param key The message key in config
     * @param defaultMessage Default message if key not found
     */
    public static void sendActionBar(Player player, FileConfiguration config, String key, String defaultMessage) {
        sendActionBar(player, config, key, defaultMessage, null);
    }
    
    /**
     * Translate color codes in a string using modern Adventure API
     * 
     * @param message The message with & color codes
     * @return The message with translated color codes
     */
    public static String translateColors(String message) {
        Component component = LegacyComponentSerializer.legacyAmpersand().deserialize(message);
        return LegacyComponentSerializer.legacySection().serialize(component);
    }
}
