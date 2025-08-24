package com.shoutspire.economy.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.Plugin;

import java.util.List;

/**
 * Custom command wrapper for Paper plugin compatibility
 */
public class CustomCommand extends Command {
    
    private final CommandExecutor executor;
    private final TabCompleter tabCompleter;
    
    public CustomCommand(String name, String description, CommandExecutor executor, TabCompleter tabCompleter, Plugin plugin) {
        super(name);
        this.executor = executor;
        this.tabCompleter = tabCompleter;
        setDescription(description);
    }
    
    @Override
    public boolean execute(CommandSender sender, String commandLabel, String[] args) {
        if (executor != null) {
            return executor.onCommand(sender, this, commandLabel, args);
        }
        return false;
    }
    
    @Override
    public List<String> tabComplete(CommandSender sender, String alias, String[] args) throws IllegalArgumentException {
        if (tabCompleter != null) {
            return tabCompleter.onTabComplete(sender, this, alias, args);
        }
        return super.tabComplete(sender, alias, args);
    }
}
