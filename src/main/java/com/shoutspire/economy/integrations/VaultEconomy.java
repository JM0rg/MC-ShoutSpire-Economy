package com.shoutspire.economy.integrations;

import com.shoutspire.economy.ShoutSpireEconomy;
import org.bukkit.OfflinePlayer;

import java.lang.reflect.Method;
import java.util.List;

/**
 * Vault Economy integration for ShoutSpire Economy
 * Uses reflection to avoid direct class dependencies
 */
public class VaultEconomy {
    
    private final ShoutSpireEconomy plugin;
    private final Object economyInstance;
    
    public VaultEconomy(ShoutSpireEconomy plugin) {
        this.plugin = plugin;
        this.economyInstance = createEconomyInstance();
    }
    
    private Object createEconomyInstance() {
        try {
            // Get Vault's classloader
            org.bukkit.plugin.Plugin vaultPlugin = plugin.getServer().getPluginManager().getPlugin("Vault");
            if (vaultPlugin == null) {
                return null;
            }
            
            ClassLoader vaultClassLoader = vaultPlugin.getClass().getClassLoader();
            Class<?> economyClass = vaultClassLoader.loadClass("net.milkbowl.vault.economy.Economy");
            
            // Create a proxy that implements the Economy interface
            @SuppressWarnings("unchecked")
            Object proxy = java.lang.reflect.Proxy.newProxyInstance(
                vaultClassLoader,
                new Class<?>[] { economyClass },
                new EconomyInvocationHandler(vaultClassLoader)
            );
            return proxy;
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to create Vault Economy proxy: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
    
    public Object getEconomyInstance() {
        return economyInstance;
    }
    
    private class EconomyInvocationHandler implements java.lang.reflect.InvocationHandler {
        private final ClassLoader vaultClassLoader;
        
        public EconomyInvocationHandler(ClassLoader vaultClassLoader) {
            this.vaultClassLoader = vaultClassLoader;
        }
        
        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            String methodName = method.getName();
            
            switch (methodName) {
                case "isEnabled":
                    return plugin.isEnabled();
                case "getName":
                    return "ShoutSpireEconomy";
                case "hasBankSupport":
                    return false;
                case "fractionalDigits":
                    return 0;
                case "format":
                    return plugin.getEconomyManager().formatBalance((Double) args[0]);
                case "currencyNamePlural":
                    return plugin.getEconomyManager().getCurrencyNamePlural();
                case "currencyNameSingular":
                    return plugin.getEconomyManager().getCurrencyNameSingular();
                case "hasAccount":
                    return true; // All players have accounts
                case "getBalance":
                    if (args[0] instanceof OfflinePlayer) {
                        return plugin.getEconomyManager().getBalance(((OfflinePlayer) args[0]).getUniqueId());
                    } else if (args[0] instanceof String) {
                        OfflinePlayer player = plugin.getServer().getOfflinePlayer((String) args[0]);
                        return plugin.getEconomyManager().getBalance(player.getUniqueId());
                    }
                    return 0.0;
                case "has":
                    if (args[0] instanceof OfflinePlayer) {
                        return plugin.getEconomyManager().getBalance(((OfflinePlayer) args[0]).getUniqueId()) >= (Double) args[1];
                    } else if (args[0] instanceof String) {
                        OfflinePlayer player = plugin.getServer().getOfflinePlayer((String) args[0]);
                        return plugin.getEconomyManager().getBalance(player.getUniqueId()) >= (Double) args[1];
                    }
                    return false;
                case "withdrawPlayer":
                    if (args[0] instanceof OfflinePlayer) {
                        boolean success = plugin.getEconomyManager().removeBalance(((OfflinePlayer) args[0]).getUniqueId(), (Double) args[1]);
                        return createEconomyResponse(success, success ? "Withdrawal successful" : "Insufficient funds");
                    } else if (args[0] instanceof String) {
                        OfflinePlayer player = plugin.getServer().getOfflinePlayer((String) args[0]);
                        boolean success = plugin.getEconomyManager().removeBalance(player.getUniqueId(), (Double) args[1]);
                        return createEconomyResponse(success, success ? "Withdrawal successful" : "Insufficient funds");
                    }
                    return createEconomyResponse(false, "Invalid player");
                case "depositPlayer":
                    if (args[0] instanceof OfflinePlayer) {
                        plugin.getEconomyManager().addBalance(((OfflinePlayer) args[0]).getUniqueId(), (Double) args[1]);
                        return createEconomyResponse(true, "Deposit successful");
                    } else if (args[0] instanceof String) {
                        OfflinePlayer player = plugin.getServer().getOfflinePlayer((String) args[0]);
                        plugin.getEconomyManager().addBalance(player.getUniqueId(), (Double) args[1]);
                        return createEconomyResponse(true, "Deposit successful");
                    }
                    return createEconomyResponse(false, "Invalid player");
                case "createBank":
                case "deleteBank":
                case "bankBalance":
                case "bankHas":
                case "bankWithdraw":
                case "bankDeposit":
                case "isBankOwner":
                case "isBankMember":
                case "getBanks":
                case "createPlayerAccount":
                    // Bank operations not supported
                    return createEconomyResponse(false, "Bank operations not supported");
                default:
                    return null;
            }
        }
        
        private Object createEconomyResponse(boolean success, String message) {
            try {
                Class<?> responseClass = vaultClassLoader.loadClass("net.milkbowl.vault.economy.EconomyResponse");
                Class<?> responseTypeClass = vaultClassLoader.loadClass("net.milkbowl.vault.economy.EconomyResponse$ResponseType");
                
                @SuppressWarnings("unchecked")
                Object responseType = Enum.valueOf((Class<Enum>) responseTypeClass, success ? "SUCCESS" : "FAILURE");
                
                return responseClass.getConstructor(double.class, double.class, responseTypeClass, String.class)
                    .newInstance(0.0, 0.0, responseType, message);
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to create EconomyResponse: " + e.getMessage());
                e.printStackTrace();
                return null;
            }
        }
    }
}
