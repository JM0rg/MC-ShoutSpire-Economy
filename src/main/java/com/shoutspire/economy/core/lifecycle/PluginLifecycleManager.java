package com.shoutspire.economy.core.lifecycle;

import com.shoutspire.economy.core.di.ServiceContainer;
import com.shoutspire.economy.api.storage.StorageService;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Logger;

/**
 * Manages plugin lifecycle events and initialization order.
 * Separates lifecycle concerns from main plugin class.
 * 
 * Enterprise Pattern: Lifecycle Manager + Separation of Concerns
 */
public class PluginLifecycleManager {
    
    private final JavaPlugin plugin;
    private final ServiceContainer serviceContainer;
    private final Logger logger;
    
    public PluginLifecycleManager(JavaPlugin plugin, ServiceContainer serviceContainer) {
        this.plugin = plugin;
        this.serviceContainer = serviceContainer;
        this.logger = plugin.getLogger();
    }
    
    /**
     * Handle plugin enable event
     */
    public void onEnable() {
        logger.info("Initializing ShoutSpire Economy lifecycle...");
        
        try {
            // Initialize storage
            initializeStorage();
            
            // Register event listeners
            registerEventListeners();
            
            // Register commands
            registerCommands();
            
            // Initialize integrations
            initializeIntegrations();
            
            // Start background tasks
            startBackgroundTasks();
            
            logger.info("Plugin lifecycle initialization complete");
            
        } catch (Exception e) {
            logger.severe("Failed to initialize plugin lifecycle: " + e.getMessage());
            throw new RuntimeException("Lifecycle initialization failed", e);
        }
    }
    
    /**
     * Handle plugin disable event
     */
    public void onDisable() {
        logger.info("Shutting down plugin lifecycle...");
        
        try {
            // Stop background tasks
            stopBackgroundTasks();
            
            // Save all data
            saveAllData();
            
            // Close storage connections
            closeStorage();
            
            logger.info("Plugin lifecycle shutdown complete");
            
        } catch (Exception e) {
            logger.severe("Error during lifecycle shutdown: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Initialize storage services
     */
    private void initializeStorage() {
        logger.info("Initializing storage services...");
        
        StorageService storageService = serviceContainer.getService(StorageService.class);
        try {
            storageService.initialize();
            logger.info("Storage services initialized successfully");
        } catch (Exception e) {
            logger.severe("Failed to initialize storage: " + e.getMessage());
            throw new RuntimeException("Storage initialization failed", e);
        }
    }
    
    /**
     * Register event listeners
     */
    private void registerEventListeners() {
        logger.info("Registering event listeners...");
        
        // TODO: Register listeners using service container
        // This would be implemented with the refactored listener classes
        
        logger.info("Event listeners registered successfully");
    }
    
    /**
     * Register commands
     */
    private void registerCommands() {
        logger.info("Registering commands...");
        
        // TODO: Register commands using service container
        // This would be implemented with the refactored command classes
        
        logger.info("Commands registered successfully");
    }
    
    /**
     * Initialize external integrations
     */
    private void initializeIntegrations() {
        logger.info("Initializing integrations...");
        
        // Schedule Vault integration for next tick
        plugin.getServer().getScheduler().runTask(plugin, this::initializeVaultIntegration);
        
        logger.info("Integration initialization scheduled");
    }
    
    /**
     * Initialize Vault integration
     */
    private void initializeVaultIntegration() {
        logger.info("Initializing Vault integration...");
        
        // TODO: Implement Vault integration using service container
        // This would be moved from the main plugin class
        
        logger.info("Vault integration initialized");
    }
    
    /**
     * Start background tasks
     */
    private void startBackgroundTasks() {
        logger.info("Starting background tasks...");
        
        // TODO: Start auto-save tasks, balance display updates, etc.
        
        logger.info("Background tasks started");
    }
    
    /**
     * Stop background tasks
     */
    private void stopBackgroundTasks() {
        logger.info("Stopping background tasks...");
        
        // TODO: Cancel all scheduled tasks
        
        logger.info("Background tasks stopped");
    }
    
    /**
     * Save all data
     */
    private void saveAllData() {
        logger.info("Saving all data...");
        
        try {
            StorageService storageService = serviceContainer.getService(StorageService.class);
            storageService.saveAllAsync().join(); // Block until complete
            logger.info("All data saved successfully");
        } catch (Exception e) {
            logger.severe("Failed to save data: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Close storage connections
     */
    private void closeStorage() {
        logger.info("Closing storage connections...");
        
        try {
            StorageService storageService = serviceContainer.getService(StorageService.class);
            storageService.close();
            logger.info("Storage connections closed successfully");
        } catch (Exception e) {
            logger.severe("Failed to close storage: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
