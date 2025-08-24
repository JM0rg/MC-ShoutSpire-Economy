package com.shoutspire.economy.core.di;

import com.shoutspire.economy.api.economy.EconomyService;
import com.shoutspire.economy.api.storage.StorageService;
import com.shoutspire.economy.core.config.ConfigurationManager;
import com.shoutspire.economy.core.lifecycle.PluginLifecycleManager;
import com.shoutspire.economy.services.economy.EconomyServiceImpl;
// import com.shoutspire.economy.services.storage.DatabaseStorageService;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Dependency Injection Container following Inversion of Control principle.
 * Manages service lifecycle and dependencies.
 * 
 * Enterprise Pattern: Service Locator + Factory
 */
public class ServiceContainer {
    
    private final JavaPlugin plugin;
    private final ConfigurationManager configManager;
    private final Map<Class<?>, Object> services;
    private final Logger logger;
    private boolean initialized = false;
    
    public ServiceContainer(JavaPlugin plugin, ConfigurationManager configManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.services = new ConcurrentHashMap<>();
        this.logger = plugin.getLogger();
    }
    
    /**
     * Initialize all services in dependency order
     */
    public void initialize() {
        if (initialized) {
            throw new IllegalStateException("ServiceContainer already initialized");
        }
        
        logger.info("Initializing service container...");
        
        try {
            // Register configuration manager first
            registerService(ConfigurationManager.class, configManager);
            
            // Register core services
            registerCoreServices();
            
            // Register business services
            registerBusinessServices();
            
            // Register lifecycle manager last
            registerLifecycleManager();
            
            initialized = true;
            logger.info("Service container initialized successfully");
            
        } catch (Exception e) {
            logger.severe("Failed to initialize service container: " + e.getMessage());
            throw new RuntimeException("Service container initialization failed", e);
        }
    }
    
    /**
     * Register core infrastructure services
     */
    private void registerCoreServices() {
        // Storage service - TODO: Implement DatabaseStorageService
        // StorageService storageService = new DatabaseStorageService(plugin, configManager);
        // registerService(StorageService.class, storageService);
    }
    
    /**
     * Register business logic services
     */
    private void registerBusinessServices() {
        // Economy service - TODO: Complete after StorageService implementation
        // StorageService storageService = getService(StorageService.class);
        // EconomyService economyService = new EconomyServiceImpl(plugin, configManager, storageService);
        // registerService(EconomyService.class, economyService);
    }
    
    /**
     * Register lifecycle manager
     */
    private void registerLifecycleManager() {
        PluginLifecycleManager lifecycleManager = new PluginLifecycleManager(plugin, this);
        registerService(PluginLifecycleManager.class, lifecycleManager);
    }
    
    /**
     * Register a service instance
     */
    public <T> void registerService(Class<T> serviceClass, T serviceInstance) {
        if (serviceInstance == null) {
            throw new IllegalArgumentException("Service instance cannot be null");
        }
        
        services.put(serviceClass, serviceInstance);
        logger.fine("Registered service: " + serviceClass.getSimpleName());
    }
    
    /**
     * Get a service instance
     */
    @SuppressWarnings("unchecked")
    public <T> T getService(Class<T> serviceClass) {
        Object service = services.get(serviceClass);
        
        if (service == null) {
            throw new IllegalArgumentException("Service not found: " + serviceClass.getSimpleName());
        }
        
        return (T) service;
    }
    
    /**
     * Check if a service is registered
     */
    public boolean hasService(Class<?> serviceClass) {
        return services.containsKey(serviceClass);
    }
    
    /**
     * Shutdown all services
     */
    public void shutdown() {
        logger.info("Shutting down service container...");
        
        // Shutdown services in reverse order
        services.values().forEach(service -> {
            if (service instanceof AutoCloseable) {
                try {
                    ((AutoCloseable) service).close();
                } catch (Exception e) {
                    logger.warning("Error shutting down service " + service.getClass().getSimpleName() + ": " + e.getMessage());
                }
            }
        });
        
        services.clear();
        logger.info("Service container shutdown complete");
    }
    
    /**
     * Get all registered service classes
     */
    public Class<?>[] getRegisteredServices() {
        return services.keySet().toArray(new Class<?>[0]);
    }
}
