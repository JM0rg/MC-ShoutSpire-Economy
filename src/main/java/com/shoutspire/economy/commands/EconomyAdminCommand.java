package com.shoutspire.economy.commands;

import com.shoutspire.economy.ShoutSpireEconomy;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Economy admin command handler
 * Handles: /economyadmin, /ecoadmin
 */
public class EconomyAdminCommand implements CommandExecutor, TabCompleter {
    
    private final ShoutSpireEconomy plugin;
    private final MiniMessage miniMessage;
    
    public EconomyAdminCommand(ShoutSpireEconomy plugin) {
        this.plugin = plugin;
        this.miniMessage = MiniMessage.miniMessage();
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("shoutspire.economy.admin")) {
            String message = plugin.getConfig().getString("messages.no-permission", "&cYou don't have permission to do that!");
            sender.sendMessage(miniMessage.deserialize(message));
            return true;
        }
        
        if (args.length == 0) {
            return handleHelp(sender);
        }
        
        String subCommand = args[0].toLowerCase();
        
        switch (subCommand) {
            case "set":
                return handleSet(sender, args);
                
            case "add":
                return handleAdd(sender, args);
                
            case "remove":
                return handleRemove(sender, args);
                
            case "reload":
                return handleReload(sender);
                
            case "info":
                return handleInfo(sender);
                
            case "help":
                return handleHelp(sender);
                
            default:
                return handleHelp(sender);
        }
    }
    
    /**
     * Handle set balance command
     */
    private boolean handleSet(CommandSender sender, String[] args) {
        if (args.length != 3) {
            sender.sendMessage(miniMessage.deserialize("<red>Usage: /ecoadmin set <player> <amount>"));
            return true;
        }
        
        Player targetPlayer = plugin.getServer().getPlayer(args[1]);
        if (targetPlayer == null) {
            String message = plugin.getConfig().getString("messages.player-not-found", "&cPlayer not found!");
            sender.sendMessage(miniMessage.deserialize(message));
            return true;
        }
        
        try {
            double amount = Double.parseDouble(args[2]);
            if (amount < 0) {
                sender.sendMessage(miniMessage.deserialize("<red>Amount cannot be negative!"));
                return true;
            }
            
            plugin.getEconomyManager().setBalance(targetPlayer, amount);
            
            String message = plugin.getConfig().getString("messages.player-balance-set", "&aSet {player}'s balance to &e{amount} {currency}&a!");
            message = message.replace("{player}", targetPlayer.getName())
                           .replace("{amount}", String.valueOf((int)amount))
                           .replace("{currency}", plugin.getEconomyManager().formatBalance(amount));
            
            sender.sendMessage(miniMessage.deserialize(message));
            
            // Notify target player
            targetPlayer.sendMessage(miniMessage.deserialize("<green>Your balance has been set to <yellow>" + 
                plugin.getEconomyManager().formatBalance(amount) + "</yellow> by an administrator."));
            
            return true;
        } catch (NumberFormatException e) {
            String message = plugin.getConfig().getString("messages.invalid-amount", "&cInvalid amount! Please enter a positive number.");
            sender.sendMessage(miniMessage.deserialize(message));
            return true;
        }
    }
    
    /**
     * Handle add balance command
     */
    private boolean handleAdd(CommandSender sender, String[] args) {
        if (args.length != 3) {
            sender.sendMessage(miniMessage.deserialize("<red>Usage: /ecoadmin add <player> <amount>"));
            return true;
        }
        
        Player targetPlayer = plugin.getServer().getPlayer(args[1]);
        if (targetPlayer == null) {
            String message = plugin.getConfig().getString("messages.player-not-found", "&cPlayer not found!");
            sender.sendMessage(miniMessage.deserialize(message));
            return true;
        }
        
        try {
            double amount = Double.parseDouble(args[2]);
            if (amount <= 0) {
                sender.sendMessage(miniMessage.deserialize("<red>Amount must be positive!"));
                return true;
            }
            
            plugin.getEconomyManager().addBalance(targetPlayer, amount);
            
            String message = plugin.getConfig().getString("messages.player-balance-added", "&aAdded &e{amount} {currency} &ato {player}'s balance!");
            message = message.replace("{player}", targetPlayer.getName())
                           .replace("{amount}", String.valueOf((int)amount))
                           .replace("{currency}", plugin.getEconomyManager().formatBalance(amount));
            
            sender.sendMessage(miniMessage.deserialize(message));
            
            // Notify target player
            targetPlayer.sendMessage(miniMessage.deserialize("<green>You received <yellow>" + 
                plugin.getEconomyManager().formatBalance(amount) + "</yellow> from an administrator."));
            
            return true;
        } catch (NumberFormatException e) {
            String message = plugin.getConfig().getString("messages.invalid-amount", "&cInvalid amount! Please enter a positive number.");
            sender.sendMessage(miniMessage.deserialize(message));
            return true;
        }
    }
    
    /**
     * Handle remove balance command
     */
    private boolean handleRemove(CommandSender sender, String[] args) {
        if (args.length != 3) {
            sender.sendMessage(miniMessage.deserialize("<red>Usage: /ecoadmin remove <player> <amount>"));
            return true;
        }
        
        Player targetPlayer = plugin.getServer().getPlayer(args[1]);
        if (targetPlayer == null) {
            String message = plugin.getConfig().getString("messages.player-not-found", "&cPlayer not found!");
            sender.sendMessage(miniMessage.deserialize(message));
            return true;
        }
        
        try {
            double amount = Double.parseDouble(args[2]);
            if (amount <= 0) {
                sender.sendMessage(miniMessage.deserialize("<red>Amount must be positive!"));
                return true;
            }
            
            boolean success = plugin.getEconomyManager().removeBalance(targetPlayer, amount);
            
            if (success) {
                String message = plugin.getConfig().getString("messages.player-balance-removed", "&aRemoved &e{amount} {currency} &afrom {player}'s balance!");
                message = message.replace("{player}", targetPlayer.getName())
                               .replace("{amount}", String.valueOf((int)amount))
                               .replace("{currency}", plugin.getEconomyManager().formatBalance(amount));
                
                sender.sendMessage(miniMessage.deserialize(message));
                
                // Notify target player
                targetPlayer.sendMessage(miniMessage.deserialize("<yellow>" + 
                    plugin.getEconomyManager().formatBalance(amount) + "</yellow> was removed from your balance by an administrator."));
            } else {
                sender.sendMessage(miniMessage.deserialize("<red>Player doesn't have enough balance!"));
            }
            
            return true;
        } catch (NumberFormatException e) {
            String message = plugin.getConfig().getString("messages.invalid-amount", "&cInvalid amount! Please enter a positive number.");
            sender.sendMessage(miniMessage.deserialize(message));
            return true;
        }
    }
    
    /**
     * Handle reload command
     */
    private boolean handleReload(CommandSender sender) {
        plugin.reloadConfig();
        plugin.getBalanceDisplayManager().reload();
        
        String message = plugin.getConfig().getString("messages.economy-reloaded", "&aEconomy configuration reloaded!");
        sender.sendMessage(miniMessage.deserialize(message));
        
        return true;
    }
    
    /**
     * Handle info command
     */
    private boolean handleInfo(CommandSender sender) {
        sender.sendMessage(miniMessage.deserialize("<gold><bold>ShoutSpire Economy Info</bold></gold>"));
        sender.sendMessage(miniMessage.deserialize("<yellow>Version:</yellow> <white>" + plugin.getPluginMeta().getVersion() + "</white>"));
        sender.sendMessage(miniMessage.deserialize("<yellow>Online Players:</yellow> <white>" + plugin.getServer().getOnlinePlayers().size() + "</white>"));
        sender.sendMessage(miniMessage.deserialize("<yellow>Total Minters:</yellow> <white>" + plugin.getDataManager().getAllPlacedMinters().size() + "</white>"));
        
        // Calculate total economy
        double totalBalance = 0;
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            totalBalance += plugin.getEconomyManager().getBalance(player);
        }
        sender.sendMessage(miniMessage.deserialize("<yellow>Total Virtual Balance:</yellow> <white>" + plugin.getEconomyManager().formatBalance(totalBalance) + "</white>"));
        
        return true;
    }
    
    /**
     * Handle help command
     */
    private boolean handleHelp(CommandSender sender) {
        sender.sendMessage(miniMessage.deserialize("<gold><bold>Economy Admin Commands</bold></gold>"));
        sender.sendMessage(miniMessage.deserialize("<yellow>/ecoadmin set <player> <amount></yellow> <gray>- Set player's balance</gray>"));
        sender.sendMessage(miniMessage.deserialize("<yellow>/ecoadmin add <player> <amount></yellow> <gray>- Add to player's balance</gray>"));
        sender.sendMessage(miniMessage.deserialize("<yellow>/ecoadmin remove <player> <amount></yellow> <gray>- Remove from player's balance</gray>"));
        sender.sendMessage(miniMessage.deserialize("<yellow>/ecoadmin reload</yellow> <gray>- Reload configuration</gray>"));
        sender.sendMessage(miniMessage.deserialize("<yellow>/ecoadmin info</yellow> <gray>- Show economy information</gray>"));
        
        return true;
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("shoutspire.economy.admin")) {
            return new ArrayList<>();
        }
        
        List<String> completions = new ArrayList<>();
        
        if (args.length == 1) {
            List<String> subCommands = Arrays.asList("set", "add", "remove", "reload", "info", "help");
            String input = args[0].toLowerCase();
            
            for (String subCommand : subCommands) {
                if (subCommand.startsWith(input)) {
                    completions.add(subCommand);
                }
            }
        } else if (args.length == 2) {
            String subCommand = args[0].toLowerCase();
            
            if (subCommand.equals("set") || subCommand.equals("add") || subCommand.equals("remove")) {
                // Tab complete player names
                String input = args[1].toLowerCase();
                for (Player player : plugin.getServer().getOnlinePlayers()) {
                    if (player.getName().toLowerCase().startsWith(input)) {
                        completions.add(player.getName());
                    }
                }
            }
        } else if (args.length == 3) {
            String subCommand = args[0].toLowerCase();
            
            if (subCommand.equals("set") || subCommand.equals("add") || subCommand.equals("remove")) {
                // Suggest common amounts
                List<String> amounts = Arrays.asList("1", "10", "100", "1000", "10000");
                String input = args[2];
                
                for (String amount : amounts) {
                    if (amount.startsWith(input)) {
                        completions.add(amount);
                    }
                }
            }
        }
        
        return completions;
    }
}
