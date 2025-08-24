package com.shoutspire.economy;

import com.shoutspire.economy.commands.*;
import com.shoutspire.economy.items.GoldCoin;
import com.shoutspire.economy.listeners.*;
import com.shoutspire.economy.managers.*;
import com.shoutspire.economy.storage.DataManager;
import com.shoutspire.economy.integrations.VaultEconomy;
import org.bstats.bukkit.Metrics;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.ServicesManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;
import java.util.logging.Logger;

/**
 * ShoutSpire Economy Plugin
 * A medieval fantasy economy system featuring physical gold coins and banking
 */
public final class ShoutSpireEconomy extends JavaPlugin {

    private static ShoutSpireEconomy instance;
    private Logger logger;
    
    // Managers
    private DataManager dataManager;
    private EconomyManager economyManager;
    private MinterManager minterManager;
    private BankManager bankManager;
    private BalanceDisplayManager balanceDisplayManager;
    private PlacedMinterManager placedMinterManager;
    
    // Items
    private GoldCoin goldCoin;
    private com.shoutspire.economy.items.MinterItem minterItem;

    @Override
    public void onEnable() {
        instance = this;
        logger = getLogger();
        
        logger.info("Starting ShoutSpire Economy v" + getPluginMeta().getVersion());
        
        // Initialize configuration
        saveDefaultConfig();
        
        // Initialize managers
        initializeManagers();
        
        // Initialize custom items
        initializeItems();
        
        // Register listeners
        registerListeners();
        
        // Register commands
        registerCommands();
        
        // Load placed minters from database
        placedMinterManager.loadAllPlacedMinters();
        
        // Register Vault integration after server startup (delayed)
        getServer().getScheduler().runTask(this, this::registerVaultIntegration);
        
        // Initialize metrics
        new Metrics(this, 19284); // Replace with actual bStats plugin ID
        
        logger.info("ShoutSpire Economy has been enabled successfully!");
    }

    @Override
    public void onDisable() {
        logger.info("Shutting down ShoutSpire Economy...");
        
        // Save all data
        if (dataManager != null) {
            dataManager.saveAllData();
        }
        
        // Cleanup managers
        if (balanceDisplayManager != null) {
            balanceDisplayManager.shutdown();
        }
        
        logger.info("ShoutSpire Economy has been disabled.");
    }
    
    private void initializeManagers() {
        dataManager = new DataManager(this);
        economyManager = new EconomyManager(this);
        minterManager = new MinterManager(this);
        bankManager = new BankManager(this);
        balanceDisplayManager = new BalanceDisplayManager(this);
        placedMinterManager = new PlacedMinterManager(this);
    }
    
    private void initializeItems() {
        goldCoin = new GoldCoin(this);
        minterItem = new com.shoutspire.economy.items.MinterItem(this);
    }
    
    private void registerListeners() {
        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        getServer().getPluginManager().registerEvents(new MinterListener(this), this);
        getServer().getPluginManager().registerEvents(new BankListener(this), this);
    }
    
    private void registerCommands() {
        // Register commands using custom command wrapper (Paper plugin compatible)
        try {
            // Register economy command
            EconomyCommand economyCommand = new EconomyCommand(this);
            CustomCommand economyCmd = new CustomCommand("economy", "Main economy command", economyCommand, economyCommand, this);
            economyCmd.setAliases(Arrays.asList("eco", "money", "bal", "balance"));
            getServer().getCommandMap().register(getPluginMeta().getName(), economyCmd);
            
            // Register bank command
            BankCommand bankCommand = new BankCommand(this);
            CustomCommand bankCmd = new CustomCommand("bank", "Banking system commands", bankCommand, bankCommand, this);
            getServer().getCommandMap().register(getPluginMeta().getName(), bankCmd);
            
            // Register minter command
            MinterCommand minterCommand = new MinterCommand(this);
            CustomCommand minterCmd = new CustomCommand("minter", "Minter management commands", minterCommand, minterCommand, this);
            getServer().getCommandMap().register(getPluginMeta().getName(), minterCmd);
            
            // Register economyadmin command
            EconomyAdminCommand economyAdminCommand = new EconomyAdminCommand(this);
            CustomCommand economyAdminCmd = new CustomCommand("economyadmin", "Economy administration commands", economyAdminCommand, economyAdminCommand, this);
            economyAdminCmd.setAliases(Arrays.asList("ecoadmin"));
            getServer().getCommandMap().register(getPluginMeta().getName(), economyAdminCmd);
            
            logger.info("Commands registered successfully!");
        } catch (Exception e) {
            logger.severe("Failed to register commands: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private void registerVaultIntegration() {
        Plugin vaultPlugin = getServer().getPluginManager().getPlugin("Vault");
        if (vaultPlugin == null || !vaultPlugin.isEnabled()) {
            logger.severe("Vault not found or not enabled! This plugin requires Vault to function.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        
        logger.info("Found Vault v" + vaultPlugin.getPluginMeta().getVersion() + ", attempting integration...");
        
        try {
            // Try to load the Economy class from Vault's classloader
            ClassLoader vaultClassLoader = vaultPlugin.getClass().getClassLoader();
            Class<?> economyClass = vaultClassLoader.loadClass("net.milkbowl.vault.economy.Economy");
            
            logger.info("Successfully loaded Vault Economy class");
            
            // Register our economy implementation with Vault
            ServicesManager servicesManager = getServer().getServicesManager();
            VaultEconomy vaultEconomy = new VaultEconomy(this);
            Object economyInstance = vaultEconomy.getEconomyInstance();
            
            if (economyInstance == null) {
                logger.severe("Failed to create economy instance!");
                getServer().getPluginManager().disablePlugin(this);
                return;
            }
            
            @SuppressWarnings("unchecked")
            Class<Object> economyClassCast = (Class<Object>) economyClass;
            servicesManager.register(economyClassCast, economyInstance, this, ServicePriority.Normal);
            logger.info("Vault economy integration registered successfully!");
            
        } catch (ClassNotFoundException e) {
            logger.severe("Vault Economy class not found! Vault version may be incompatible.");
            logger.severe("Error: " + e.getMessage());
            getServer().getPluginManager().disablePlugin(this);
        } catch (Exception e) {
            logger.severe("Failed to register Vault integration: " + e.getMessage());
            e.printStackTrace();
            getServer().getPluginManager().disablePlugin(this);
        }
    }
    
    // Getters for managers and components
    public static ShoutSpireEconomy getInstance() {
        return instance;
    }
    
    public DataManager getDataManager() {
        return dataManager;
    }
    
    public EconomyManager getEconomyManager() {
        return economyManager;
    }
    
    public MinterManager getMinterManager() {
        return minterManager;
    }
    
    public BankManager getBankManager() {
        return bankManager;
    }
    
    public BalanceDisplayManager getBalanceDisplayManager() {
        return balanceDisplayManager;
    }
    
    public GoldCoin getGoldCoin() {
        return goldCoin;
    }
    
    public com.shoutspire.economy.items.MinterItem getMinterItem() {
        return minterItem;
    }
    
    public PlacedMinterManager getPlacedMinterManager() {
        return placedMinterManager;
    }
}
