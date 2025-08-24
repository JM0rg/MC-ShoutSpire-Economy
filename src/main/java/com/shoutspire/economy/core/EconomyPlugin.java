package com.shoutspire.economy.core;

import com.shoutspire.economy.core.config.ConfigurationManager;
import com.shoutspire.economy.core.di.ServiceContainer;
import com.shoutspire.economy.core.lifecycle.PluginLifecycleManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Logger;

/**
 * Main plugin class following Single Responsibility Principle.
 * Delegates initialization and lifecycle management to specialized components.
 * 
 * Enterprise Pattern: Facade + Dependency Injection Container
 */
public final class EconomyPlugin extends JavaPlugin {
    
    private static EconomyPlugin instance;
    private ServiceContainer serviceContainer;
    private PluginLifecycleManager lifecycleManager;
    private Logger logger;

    @Override
    public void onEnable() {
        instance = this;
        logger = getLogger();
        
        try {
            // Initialize core services
            initializeCore();
            
            // Delegate lifecycle management
            lifecycleManager = serviceContainer.getService(PluginLifecycleManager.class);
            lifecycleManager.onEnable();
            
            logger.info("ShoutSpire Economy v" + getPluginMeta().getVersion() + " enabled successfully!");
            
        } catch (Exception e) {
            logger.severe("Failed to enable plugin: " + e.getMessage());
            e.printStackTrace();
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        logger.info("Shutting down ShoutSpire Economy...");
        
        try {
            if (lifecycleManager != null) {
                lifecycleManager.onDisable();
            }
            
            if (serviceContainer != null) {
                serviceContainer.shutdown();
            }
            
        } catch (Exception e) {
            logger.severe("Error during shutdown: " + e.getMessage());
            e.printStackTrace();
        }
        
        logger.info("ShoutSpire Economy disabled.");
    }
    
    /**
     * Initialize core services and dependency injection container
     */
    private void initializeCore() {
        // Initialize configuration first
        ConfigurationManager configManager = new ConfigurationManager(this);
        
        // Initialize service container with configuration
        serviceContainer = new ServiceContainer(this, configManager);
        
        // Register all services
        serviceContainer.initialize();
    }
    
    /**
     * Get the plugin instance (Singleton pattern)
     * @return Plugin instance
     */
    public static EconomyPlugin getInstance() {
        return instance;
    }
    
    /**
     * Get a service from the container
     * @param serviceClass Service class to retrieve
     * @param <T> Service type
     * @return Service instance
     */
    public <T> T getService(Class<T> serviceClass) {
        return serviceContainer.getService(serviceClass);
    }
    
    /**
     * Get the service container for advanced usage
     * @return Service container
     */
    public ServiceContainer getServiceContainer() {
        return serviceContainer;
    }
}
