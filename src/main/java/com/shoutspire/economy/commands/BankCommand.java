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
 * Bank command handler
 * Handles: /bank
 */
public class BankCommand implements CommandExecutor, TabCompleter {
    
    private final ShoutSpireEconomy plugin;
    private final MiniMessage miniMessage;
    
    public BankCommand(ShoutSpireEconomy plugin) {
        this.plugin = plugin;
        this.miniMessage = MiniMessage.miniMessage();
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(miniMessage.deserialize("<red>This command can only be used by players!"));
            return true;
        }
        
        Player player = (Player) sender;
        
        if (args.length == 0) {
            return handleHelp(player);
        }
        
        String subCommand = args[0].toLowerCase();
        
        switch (subCommand) {
            case "deposit":
                return handleDeposit(player, args);
                
            case "withdraw":
                return handleWithdraw(player, args);
                
            case "balance":
                return handleBalance(player);
                
            case "help":
                return handleHelp(player);
                
            default:
                return handleHelp(player);
        }
    }
    
    /**
     * Handle deposit command
     */
    private boolean handleDeposit(Player player, String[] args) {
        if (args.length == 1) {
            // Deposit all gold coins
            return plugin.getBankManager().depositAllCoins(player);
        } else if (args.length == 2) {
            // Deposit specific amount
            try {
                int amount = Integer.parseInt(args[1]);
                if (amount <= 0) {
                    String message = plugin.getConfig().getString("messages.invalid-amount", "&cInvalid amount! Please enter a positive number.");
                    player.sendMessage(miniMessage.deserialize(message));
                    return true;
                }
                return plugin.getBankManager().depositCoins(player, amount);
            } catch (NumberFormatException e) {
                String message = plugin.getConfig().getString("messages.invalid-amount", "&cInvalid amount! Please enter a positive number.");
                player.sendMessage(miniMessage.deserialize(message));
                return true;
            }
        }
        
        return false;
    }
    
    /**
     * Handle withdraw command
     */
    private boolean handleWithdraw(Player player, String[] args) {
        if (args.length != 2) {
            player.sendMessage(miniMessage.deserialize("<red>Usage: /bank withdraw <amount>"));
            return true;
        }
        
        try {
            int amount = Integer.parseInt(args[1]);
            if (amount <= 0) {
                String message = plugin.getConfig().getString("messages.invalid-amount", "&cInvalid amount! Please enter a positive number.");
                player.sendMessage(miniMessage.deserialize(message));
                return true;
            }
            
            return plugin.getBankManager().withdrawCoins(player, amount);
        } catch (NumberFormatException e) {
            String message = plugin.getConfig().getString("messages.invalid-amount", "&cInvalid amount! Please enter a positive number.");
            player.sendMessage(miniMessage.deserialize(message));
            return true;
        }
    }
    
    /**
     * Handle balance command
     */
    private boolean handleBalance(Player player) {
        double balance = plugin.getEconomyManager().getBalance(player);
        String formattedBalance = plugin.getEconomyManager().formatBalance(balance);
        
        String message = plugin.getConfig().getString("messages.balance", "§6Your balance: §e{currency}");
        message = message.replace("{currency}", formattedBalance);
        
        player.sendMessage(message);
        
        // Also show physical coins in inventory
        int physicalCoins = plugin.getGoldCoin().countGoldCoinsInInventory(player.getInventory().getContents());
        player.sendMessage("§7Physical coins in inventory: §e" + physicalCoins);
        
        // Show max withdrawal amount
        int maxWithdraw = plugin.getBankManager().getMaxWithdrawAmount(player);
        player.sendMessage("§7Max withdrawal (inventory space): §e" + maxWithdraw);
        
        return true;
    }
    
    /**
     * Handle help command
     */
    private boolean handleHelp(Player player) {
        player.sendMessage(miniMessage.deserialize("<gold><bold>Banking System Help</bold></gold>"));
        player.sendMessage(miniMessage.deserialize("<yellow>/bank balance</yellow> <gray>- Show your virtual and physical balance</gray>"));
        player.sendMessage(miniMessage.deserialize("<yellow>/bank deposit</yellow> <gray>- Deposit all physical gold coins</gray>"));
        player.sendMessage(miniMessage.deserialize("<yellow>/bank deposit <amount></yellow> <gray>- Deposit specific amount of coins</gray>"));
        player.sendMessage(miniMessage.deserialize("<yellow>/bank withdraw <amount></yellow> <gray>- Withdraw coins as physical items</gray>"));
        player.sendMessage(miniMessage.deserialize(""));
        player.sendMessage(miniMessage.deserialize("<gray>Quick deposit: Shift + Right-click with gold coins!</gray>"));
        player.sendMessage(miniMessage.deserialize("<gray>Virtual balance is safe from death and used for transactions.</gray>"));
        
        return true;
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        
        if (args.length == 1) {
            List<String> subCommands = Arrays.asList("deposit", "withdraw", "balance", "help");
            String input = args[0].toLowerCase();
            
            for (String subCommand : subCommands) {
                if (subCommand.startsWith(input)) {
                    completions.add(subCommand);
                }
            }
        } else if (args.length == 2) {
            String subCommand = args[0].toLowerCase();
            
            if (subCommand.equals("deposit") || subCommand.equals("withdraw")) {
                // Suggest common amounts
                List<String> amounts = Arrays.asList("1", "5", "10", "25", "50", "100", "all");
                String input = args[1].toLowerCase();
                
                for (String amount : amounts) {
                    if (amount.startsWith(input)) {
                        completions.add(amount);
                    }
                }
                
                // For withdraw, also suggest current balance
                if (subCommand.equals("withdraw") && sender instanceof Player) {
                    Player player = (Player) sender;
                    double balance = plugin.getEconomyManager().getBalance(player);
                    String balanceStr = String.valueOf((int)balance);
                    if (balanceStr.startsWith(args[1])) {
                        completions.add(balanceStr);
                    }
                }
            }
        }
        
        return completions;
    }
}
