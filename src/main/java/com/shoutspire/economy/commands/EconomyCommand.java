package com.shoutspire.economy.commands;

import com.shoutspire.economy.ShoutSpireEconomy;
import com.shoutspire.economy.utils.MessageUtil;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Main economy command handler
 * Handles: /economy, /eco, /money, /bal, /balance
 */
public class EconomyCommand implements CommandExecutor, TabCompleter {
    
    private final ShoutSpireEconomy plugin;
    private final MiniMessage miniMessage;
    
    public EconomyCommand(ShoutSpireEconomy plugin) {
        this.plugin = plugin;
        this.miniMessage = MiniMessage.miniMessage();
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            // Show balance
            return handleBalance(sender, null);
        }
        
        String subCommand = args[0].toLowerCase();
        
        switch (subCommand) {
            case "balance":
            case "bal":
                if (args.length == 1) {
                    return handleBalance(sender, null);
                } else if (args.length == 2) {
                    return handleBalance(sender, args[1]);
                }
                break;
                
            case "help":
                return handleHelp(sender);
                
            default:
                // Try to interpret as player name for balance check
                return handleBalance(sender, args[0]);
        }
        
        return false;
    }
    
    /**
     * Handle balance command
     */
    private boolean handleBalance(CommandSender sender, String targetPlayerName) {
        if (targetPlayerName == null) {
            // Show own balance
            if (!(sender instanceof Player)) {
                sender.sendMessage(miniMessage.deserialize("<red>Console cannot have a balance!"));
                return true;
            }
            
            Player player = (Player) sender;
            double balance = plugin.getEconomyManager().getBalance(player);
            String formattedBalance = plugin.getEconomyManager().formatBalance(balance);
            
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("currency", formattedBalance);
            
            MessageUtil.sendMessage(sender, plugin.getConfig(), "messages.balance", 
                "&6Your balance: &e{currency}", placeholders);
            return true;
        } else {
            // Show other player's balance
            if (!sender.hasPermission("shoutspire.economy.balance.others")) {
                MessageUtil.sendMessage(sender, plugin.getConfig(), "messages.no-permission", 
                    "&cYou don't have permission to do that!");
                return true;
            }
            
            Player targetPlayer = plugin.getServer().getPlayer(targetPlayerName);
            if (targetPlayer == null) {
                MessageUtil.sendMessage(sender, plugin.getConfig(), "messages.player-not-found", 
                    "&cPlayer not found!");
                return true;
            }
            
            double balance = plugin.getEconomyManager().getBalance(targetPlayer);
            String formattedBalance = plugin.getEconomyManager().formatBalance(balance);
            
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("player", targetPlayer.getName());
            placeholders.put("currency", formattedBalance);
            
            MessageUtil.sendMessage(sender, plugin.getConfig(), "messages.balance-other", 
                "&6{player}'s balance: &e{currency}", placeholders);
            return true;
        }
    }
    
    /**
     * Handle help command
     */
    private boolean handleHelp(CommandSender sender) {
        sender.sendMessage(miniMessage.deserialize("<gold><bold>ShoutSpire Economy Help</bold></gold>"));
        sender.sendMessage(miniMessage.deserialize("<yellow>/economy</yellow> <gray>- Show your balance</gray>"));
        sender.sendMessage(miniMessage.deserialize("<yellow>/economy <player></yellow> <gray>- Show another player's balance</gray>"));
        sender.sendMessage(miniMessage.deserialize("<yellow>/bank</yellow> <gray>- Access banking commands</gray>"));
        
        if (sender.hasPermission("shoutspire.economy.admin")) {
            sender.sendMessage(miniMessage.deserialize("<yellow>/economyadmin</yellow> <gray>- Admin commands</gray>"));
            sender.sendMessage(miniMessage.deserialize("<yellow>/refinery</yellow> <gray>- Refinery management</gray>"));
        }
        
        sender.sendMessage(miniMessage.deserialize("<gray>Shift + Right-click with gold coins to quick deposit!</gray>"));
        
        return true;
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        

        if (args.length == 1) {
            List<String> subCommands = new ArrayList<>(Arrays.asList("balance", "help"));
            
            // Add player names if has permission
            if (sender.hasPermission("shoutspire.economy.balance.others")) {
                for (Player player : plugin.getServer().getOnlinePlayers()) {
                    subCommands.add(player.getName());
                }
            }
            
            String input = args[0].toLowerCase();
            for (String subCommand : subCommands) {
                if (subCommand.toLowerCase().startsWith(input)) {
                    completions.add(subCommand);
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("balance")) {
            // Tab complete player names for balance command
            if (sender.hasPermission("shoutspire.economy.balance.others")) {
                String input = args[1].toLowerCase();
                for (Player player : plugin.getServer().getOnlinePlayers()) {
                    if (player.getName().toLowerCase().startsWith(input)) {
                        completions.add(player.getName());
                    }
                }
            }
        }
        
        return completions;
    }
}
