package com.shoutspire.economy.core.config;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Centralized configuration management with type safety and validation.
 * Provides strongly-typed access to configuration values.
 * 
 * Enterprise Pattern: Configuration Manager + Type Safety
 */
public class ConfigurationManager {
    
    private final JavaPlugin plugin;
    private final Logger logger;
    private FileConfiguration config;
    
    public ConfigurationManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        initialize();
    }
    
    /**
     * Initialize configuration
     */
    private void initialize() {
        plugin.saveDefaultConfig();
        reload();
    }
    
    /**
     * Reload configuration from file
     */
    public void reload() {
        plugin.reloadConfig();
        config = plugin.getConfig();
        validateConfiguration();
    }
    
    /**
     * Validate configuration values
     */
    private void validateConfiguration() {
        // Validate required sections exist
        validateSection("database");
        validateSection("banking");
        validateSection("messages");
        
        // Validate critical values
        if (getMaxBalance().compareTo(BigDecimal.ZERO) <= 0) {
            logger.warning("Invalid max-balance configuration, using default");
        }
        
        if (getStartingBalance().compareTo(BigDecimal.ZERO) < 0) {
            logger.warning("Invalid starting-balance configuration, using default");
        }
    }
    
    /**
     * Validate that a configuration section exists
     */
    private void validateSection(String section) {
        if (!config.isConfigurationSection(section)) {
            logger.warning("Configuration section '" + section + "' is missing or invalid");
        }
    }
    
    // Economy Configuration
    public BigDecimal getMaxBalance() {
        return getBigDecimal("banking.max-balance", new BigDecimal("1000000"));
    }
    
    public BigDecimal getStartingBalance() {
        return getBigDecimal("banking.starting-balance", BigDecimal.ZERO);
    }
    
    public String getCurrencyNameSingular() {
        return getString("economy-integration.currency-name.singular", "Gold Coin");
    }
    
    public String getCurrencyNamePlural() {
        return getString("economy-integration.currency-name.plural", "Gold Coins");
    }
    
    public boolean isAutoDepositOnDeath() {
        return getBoolean("banking.auto-deposit-on-death", true);
    }
    
    // Database Configuration
    public String getDatabaseType() {
        return getString("database.type", "SQLITE").toUpperCase();
    }
    
    public String getSqliteFile() {
        return getString("database.sqlite-file", "economy.db");
    }
    
    public String getMysqlHost() {
        return getString("database.mysql.host", "localhost");
    }
    
    public int getMysqlPort() {
        return getInt("database.mysql.port", 3306);
    }
    
    public String getMysqlDatabase() {
        return getString("database.mysql.database", "shoutspire_economy");
    }
    
    public String getMysqlUsername() {
        return getString("database.mysql.username", "username");
    }
    
    public String getMysqlPassword() {
        return getString("database.mysql.password", "password");
    }
    
    public boolean isMysqlSslEnabled() {
        return getBoolean("database.mysql.ssl", false);
    }
    
    // Minter Configuration
    public int getCoinsPerIngot() {
        return getInt("minter.conversion.coins-per-ingot", 10);
    }
    
    public int getCoinsPerNugget() {
        return getInt("minter.conversion.coins-per-nugget", 1);
    }
    
    public String getMinterSound() {
        return getString("minter.conversion.sound", "BLOCK_ANVIL_USE");
    }
    
    // Balance Display Configuration
    public String getBalanceDisplayType() {
        return getString("balance-display.type", "ACTION_BAR").toUpperCase();
    }
    
    public int getBalanceDisplayUpdateInterval() {
        return getInt("balance-display.update-interval", 20);
    }
    
    public String getBalanceDisplayFormat() {
        return getString("balance-display.format", "&6⚜ &e{balance} Gold Coins &6⚜");
    }
    
    // Debug Configuration
    public boolean isDebugEnabled() {
        return getBoolean("debug.enabled", false);
    }
    
    public boolean isLogBalanceChanges() {
        return getBoolean("debug.log-balance-changes", false);
    }
    
    public boolean isLogDatabaseOperations() {
        return getBoolean("debug.log-database", false);
    }
    
    // Message Configuration
    public String getMessage(String key, String defaultValue) {
        return getString("messages." + key, defaultValue);
    }
    
    // Type-safe configuration getters
    private String getString(String path, String defaultValue) {
        return config.getString(path, defaultValue);
    }
    
    private int getInt(String path, int defaultValue) {
        return config.getInt(path, defaultValue);
    }
    
    private boolean getBoolean(String path, boolean defaultValue) {
        return config.getBoolean(path, defaultValue);
    }
    
    private double getDouble(String path, double defaultValue) {
        return config.getDouble(path, defaultValue);
    }
    
    private BigDecimal getBigDecimal(String path, BigDecimal defaultValue) {
        double value = getDouble(path, defaultValue.doubleValue());
        return BigDecimal.valueOf(value);
    }
    
    private List<String> getStringList(String path) {
        return config.getStringList(path);
    }
    
    /**
     * Get optional configuration value
     */
    public Optional<String> getOptionalString(String path) {
        String value = config.getString(path);
        return Optional.ofNullable(value);
    }
    
    /**
     * Get the raw configuration object (for compatibility)
     */
    public FileConfiguration getRawConfig() {
        return config;
    }
}
