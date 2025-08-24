package com.shoutspire.economy.commands;

import com.shoutspire.economy.ShoutSpireEconomy;
import com.shoutspire.economy.utils.MessageUtil;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.List;

/**
 * Command handler for minter management
 */
public class MinterCommand implements CommandExecutor, TabCompleter {
    
    private final ShoutSpireEconomy plugin;
    private final MiniMessage miniMessage;
    
    public MinterCommand(ShoutSpireEconomy plugin) {
        this.plugin = plugin;
        this.miniMessage = MiniMessage.miniMessage();
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("This command can only be used by players.");
            return true;
        }
        
        Player player = (Player) sender;
        
        if (args.length == 0) {
            return handleHelp(player);
        }
        
        String subCommand = args[0].toLowerCase();
        
        switch (subCommand) {
            case "give":
            case "create":
                return handleGive(player, args);
            case "setfee":
                return handleSetFee(player, args);
            case "setrate":
                return handleSetRate(player, args);
            case "setperfect":
            case "setlucky": // Legacy support
                return handleSetPerfect(player, args);
            case "stats":
            case "info":
                return handleStats(player, args);
            case "reset":
                return handleReset(player, args);
            // Legacy commands removed
            case "help":
            default:
                return handleHelp(player);
        }
    }
    
    /**
     * Handle help command
     */
    private boolean handleHelp(Player player) {
        player.sendMessage(miniMessage.deserialize("<gold><bold>Gold Minter Commands:</bold></gold>"));
        player.sendMessage(miniMessage.deserialize("<yellow>/minter give [player] [amount]</yellow> <gray>- Give minter items to a player</gray>"));
        player.sendMessage(miniMessage.deserialize("<yellow>/minter stats</yellow> <gray>- View minter statistics (look at minter)</gray>"));
        
        if (player.hasPermission("shoutspire.minter.admin")) {
            player.sendMessage(miniMessage.deserialize(""));
            player.sendMessage(miniMessage.deserialize("<gold><bold>Admin Commands:</bold></gold>"));
            player.sendMessage(miniMessage.deserialize("<red>/minter setfee <percentage></red> <gray>- Set processing fee (look at minter)</gray>"));
            player.sendMessage(miniMessage.deserialize("<red>/minter setrate <coins></red> <gray>- Set output rate per ingot (look at minter)</gray>"));
            player.sendMessage(miniMessage.deserialize("<red>/minter setperfect <percentage></red> <gray>- Set perfect mint chance (look at minter)</gray>"));
            player.sendMessage(miniMessage.deserialize("<red>/minter reset</red> <gray>- Reset minter to default settings (look at minter)</gray>"));
        }
        
        player.sendMessage(miniMessage.deserialize(""));
        player.sendMessage(miniMessage.deserialize("<gray>To use a minter: Place the minter block and right-click with gold ingots.</gray>"));
        return true;
    }
    
    // Legacy command handlers removed - minter system now uses portable items
    
    /**
     * Legacy method - kept for compatibility but deprecated
     */
    private boolean handleRegister(Player player) {
        if (!player.hasPermission("shoutspire.economy.admin")) {
            player.sendMessage(miniMessage.deserialize("<red>You need admin permission to register minters!"));
            return true;
        }
        
        Block targetBlock = player.getTargetBlockExact(5);
        if (targetBlock == null) {
            player.sendMessage(miniMessage.deserialize("<red>You must be looking at a block!"));
            return true;
        }
        
        Location location = targetBlock.getLocation();
        
        if (plugin.getDataManager().isMinter(location)) {
            player.sendMessage(miniMessage.deserialize("<red>That block is already a minter!"));
            return true;
        }
        
        player.sendMessage(miniMessage.deserialize("<red>Legacy command! Use /minter give to get minter items instead."));
        
        return true;
    }
    
    /**
     * Handle remove command - remove a minter
     */
    private boolean handleRemove(Player player) {
        if (!player.hasPermission("shoutspire.economy.admin")) {
            player.sendMessage(miniMessage.deserialize("<red>You need admin permission to remove minters!"));
            return true;
        }
        
        Block targetBlock = player.getTargetBlockExact(5);
        if (targetBlock == null) {
            player.sendMessage(miniMessage.deserialize("<red>You must be looking at a block!"));
            return true;
        }
        
        Location location = targetBlock.getLocation();
        
        if (!plugin.getDataManager().isMinter(location)) {
            player.sendMessage(miniMessage.deserialize("<red>That block is not a minter!"));
            return true;
        }
        
        player.sendMessage(miniMessage.deserialize("<red>Legacy command! Break minter blocks to pick them up instead."));
        
        return true;
    }
    
    /**
     * Handle check command - check if a block is a minter
     */
    private boolean handleCheck(Player player) {
        Block targetBlock = player.getTargetBlockExact(5);
        if (targetBlock == null) {
            player.sendMessage(miniMessage.deserialize("<red>You must be looking at a block!"));
            return true;
        }
        
        Location location = targetBlock.getLocation();
        boolean isMinter = plugin.getDataManager().isMinter(location);
        
        player.sendMessage(miniMessage.deserialize("<yellow>Minter Check Results:</yellow>"));
        player.sendMessage(miniMessage.deserialize("<gray>Location: " + location.getWorld().getName() + " " + 
                                                   location.getBlockX() + ", " + location.getBlockY() + ", " + location.getBlockZ() + "</gray>"));
        player.sendMessage(miniMessage.deserialize("<gray>Block Type: " + targetBlock.getType() + "</gray>"));
        player.sendMessage(miniMessage.deserialize("<gray>Is Minter: " + (isMinter ? "<green>YES" : "<red>NO") + "</gray>"));
        
        return true;
    }
    
    /**
     * Handle convert command - manually convert gold items
     */
    private boolean handleConvert(Player player) {
        // Find the nearest minter or use a dummy location
        Location dummyLocation = player.getLocation();
        
        boolean success = plugin.getMinterManager().convertGoldToCoins(player, dummyLocation);
        
        if (!success) {
            player.sendMessage(miniMessage.deserialize("<red>Conversion failed! Make sure you have gold items in your inventory."));
        }
        
        return true;
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        
        if (args.length == 1) {
            List<String> subCommands = Arrays.asList("register", "remove", "check", "convert", "help");
            String partial = args[0].toLowerCase();
            
            for (String subCommand : subCommands) {
                if (subCommand.startsWith(partial)) {
                    completions.add(subCommand);
                }
            }
        }
        
        return completions;
    }
    
    /**
     * Handle give command - give minter items to a player
     */
    private boolean handleGive(Player sender, String[] args) {
        // Check permissions
        if (!sender.hasPermission("shoutspire.minter.give")) {
            sender.sendMessage(miniMessage.deserialize("<red>You don't have permission to give minter items!</red>"));
            return true;
        }
        
        // Parse arguments: /minter give [player] [amount]
        Player targetPlayer = sender; // Default to self
        int amount = 1; // Default amount
        
        if (args.length >= 2) {
            // Try to find the target player
            targetPlayer = plugin.getServer().getPlayer(args[1]);
            if (targetPlayer == null) {
                sender.sendMessage(miniMessage.deserialize("<red>Player '" + args[1] + "' not found!</red>"));
                return true;
            }
        }
        
        if (args.length >= 3) {
            // Try to parse amount
            try {
                amount = Integer.parseInt(args[2]);
                if (amount <= 0 || amount > 64) {
                    sender.sendMessage(miniMessage.deserialize("<red>Amount must be between 1 and 64!</red>"));
                    return true;
                }
            } catch (NumberFormatException e) {
                sender.sendMessage(miniMessage.deserialize("<red>Invalid amount: " + args[2] + "</red>"));
                return true;
            }
        }
        
        // Create and give minter items
        for (int i = 0; i < amount; i++) {
            ItemStack minterItem = plugin.getMinterItem().createMinterItem(targetPlayer.getUniqueId());
            
            // Try to add to inventory, drop if full
            java.util.HashMap<Integer, ItemStack> leftover = targetPlayer.getInventory().addItem(minterItem);
            if (!leftover.isEmpty()) {
                for (ItemStack item : leftover.values()) {
                    targetPlayer.getWorld().dropItemNaturally(targetPlayer.getLocation(), item);
                }
            }
        }
        
        // Send success messages
        if (targetPlayer.equals(sender)) {
            sender.sendMessage(miniMessage.deserialize("<green>You received " + amount + " minter item(s)!</green>"));
        } else {
            sender.sendMessage(miniMessage.deserialize("<green>Gave " + amount + " minter item(s) to " + targetPlayer.getName() + "!</green>"));
            targetPlayer.sendMessage(miniMessage.deserialize("<green>You received " + amount + " minter item(s) from " + sender.getName() + "!</green>"));
        }
        
        return true;
    }
    
    /**
     * Handle setfee command - set processing fee for a minter
     */
    private boolean handleSetFee(Player sender, String[] args) {
        if (!sender.hasPermission("shoutspire.minter.admin")) {
            MessageUtil.sendMessage(sender, plugin.getConfig(), "messages.no-permission", 
                "&cYou don't have permission to use this command!");
            return true;
        }
        
        if (args.length != 2) {
            sender.sendMessage("&cUsage: /minter setfee <percentage>");
            sender.sendMessage("&7Example: /minter setfee 20 (sets 20% processing fee)");
            return true;
        }
        
        double fee;
        try {
            fee = Double.parseDouble(args[1]);
            if (fee < 0 || fee > 100) {
                sender.sendMessage("&cProcessing fee must be between 0 and 100 percent!");
                return true;
            }
        } catch (NumberFormatException e) {
            sender.sendMessage("&cInvalid percentage! Please enter a number between 0 and 100.");
            return true;
        }
        
        // Get the minter the player is looking at
        var minterData = getMinterPlayerIsLookingAt(sender);
        if (minterData == null) {
            sender.sendMessage("&cYou must be looking at a minter to set its processing fee!");
            return true;
        }
        
        // Update the processing fee
        minterData.setProcessingFee(fee);
        updateMinterInDatabase(minterData);
        
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("fee", String.valueOf(fee));
        placeholders.put("minter_id", minterData.getMinterId().substring(0, 8));
        
        MessageUtil.sendMessage(sender, plugin.getConfig(), "messages.minter-fee-set", 
            "&aSet processing fee to &e{fee}%&a for minter &7{minter_id}", placeholders);
        
        return true;
    }
    
    /**
     * Handle setrate command - set output rate for a minter
     */
    private boolean handleSetRate(Player sender, String[] args) {
        if (!sender.hasPermission("shoutspire.minter.admin")) {
            MessageUtil.sendMessage(sender, plugin.getConfig(), "messages.no-permission", 
                "&cYou don't have permission to use this command!");
            return true;
        }
        
        if (args.length != 2) {
            sender.sendMessage("&cUsage: /minter setrate <coins_per_ingot>");
            sender.sendMessage("&7Example: /minter setrate 15 (sets 15 coins per gold ingot)");
            return true;
        }
        
        int rate;
        try {
            rate = Integer.parseInt(args[1]);
            if (rate < 1 || rate > 1000) {
                sender.sendMessage("&cOutput rate must be between 1 and 1000 coins per ingot!");
                return true;
            }
        } catch (NumberFormatException e) {
            sender.sendMessage("&cInvalid number! Please enter a whole number between 1 and 1000.");
            return true;
        }
        
        // Get the minter the player is looking at
        var minterData = getMinterPlayerIsLookingAt(sender);
        if (minterData == null) {
            sender.sendMessage("&cYou must be looking at a minter to set its output rate!");
            return true;
        }
        
        // Update the output rate
        minterData.setOutputRate(rate);
        updateMinterInDatabase(minterData);
        
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("rate", String.valueOf(rate));
        placeholders.put("minter_id", minterData.getMinterId().substring(0, 8));
        
        MessageUtil.sendMessage(sender, plugin.getConfig(), "messages.minter-rate-set", 
            "&aSet output rate to &e{rate} coins per ingot&a for minter &7{minter_id}", placeholders);
        
        return true;
    }
    
    /**
     * Handle setperfect command - set perfection rate for a minter
     */
    private boolean handleSetPerfect(Player sender, String[] args) {
        if (!sender.hasPermission("shoutspire.minter.admin")) {
            MessageUtil.sendMessage(sender, plugin.getConfig(), "messages.no-permission", 
                "&cYou don't have permission to use this command!");
            return true;
        }
        
        if (args.length != 2) {
            sender.sendMessage("&cUsage: /minter setperfect <percentage>");
            sender.sendMessage("&7Example: /minter setperfect 5 (sets 5% perfect mint chance)");
            return true;
        }
        
        double rate;
        try {
            rate = Double.parseDouble(args[1]);
            if (rate < 0 || rate > 100) {
                sender.sendMessage("&cPerfection rate must be between 0 and 100 percent!");
                return true;
            }
        } catch (NumberFormatException e) {
            sender.sendMessage("&cInvalid percentage! Please enter a number between 0 and 100.");
            return true;
        }
        
        // Get the minter the player is looking at
        var minterData = getMinterPlayerIsLookingAt(sender);
        if (minterData == null) {
            sender.sendMessage("&cYou must be looking at a minter to set its perfection rate!");
            return true;
        }
        
        // Update the perfection rate
        minterData.setPerfectionRate(rate);
        updateMinterInDatabase(minterData);
        
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("rate", String.valueOf(rate));
        placeholders.put("minter_id", minterData.getMinterId().substring(0, 8));
        
        MessageUtil.sendMessage(sender, plugin.getConfig(), "messages.minter-perfect-set", 
            "&aSet perfection rate to &e{rate}%&a for minter &7{minter_id}", placeholders);
        
        return true;
    }
    
    /**
     * Handle stats command - show minter statistics
     */
    private boolean handleStats(Player sender, String[] args) {
        // Get the minter the player is looking at
        var minterData = getMinterPlayerIsLookingAt(sender);
        if (minterData == null) {
            sender.sendMessage("&cYou must be looking at a minter to view its stats!");
            return true;
        }
        
        // Get owner name
        String ownerName = getPlayerName(minterData.getOwnerUuid());
        boolean isOwner = sender.getUniqueId().equals(minterData.getOwnerUuid());
        boolean canViewPrivate = isOwner || sender.hasPermission("shoutspire.minter.admin");
        
        // Build stats message
        StringBuilder stats = new StringBuilder();
        stats.append("&6&l=== Minter Statistics ===\n");
        stats.append("&7Owner: &e").append(ownerName).append("\n");
        stats.append("&7Output Rate: &e").append(minterData.getOutputRate()).append(" coins per ingot\n");
        stats.append("&7Processing Fee: &c").append(minterData.getProcessingFee()).append("%\n");
        stats.append("&7Perfection Rate: &6").append(minterData.getPerfectionRate()).append("%\n");
        
        // Debug info for troubleshooting
        if (sender.hasPermission("shoutspire.minter.admin")) {
            stats.append("&8[DEBUG] Raw values: fee=").append(minterData.getProcessingFee())
                 .append(", rate=").append(minterData.getOutputRate())
                 .append(", perfect=").append(minterData.getPerfectionRate()).append("\n");
        }
        
        if (canViewPrivate) {
            stats.append("&7Created: &e").append(formatTimestamp(minterData.getCreatedAt())).append("\n");
            if (minterData.getLastUsed() > 0) {
                stats.append("&7Last Used: &e").append(formatTimestamp(minterData.getLastUsed()));
            } else {
                stats.append("&7Last Used: &7Never");
            }
        }
        
        // Apply color code translation for consistency
        String finalStats = com.shoutspire.economy.utils.MessageUtil.translateColors(stats.toString());
        sender.sendMessage(finalStats);
        return true;
    }
    
    /**
     * Handle reset command - reset minter to default settings
     */
    private boolean handleReset(Player sender, String[] args) {
        if (!sender.hasPermission("shoutspire.minter.admin")) {
            MessageUtil.sendMessage(sender, plugin.getConfig(), "messages.no-permission", 
                "&cYou don't have permission to use this command!");
            return true;
        }
        
        // Get the minter the player is looking at
        var minterData = getMinterPlayerIsLookingAt(sender);
        if (minterData == null) {
            String message = com.shoutspire.economy.utils.MessageUtil.translateColors("&cYou must be looking at a minter to reset it!");
            sender.sendMessage(message);
            return true;
        }
        
        // Reset to default values
        minterData.setProcessingFee(0.0);
        minterData.setOutputRate(10);
        minterData.setPerfectionRate(0.0);
        updateMinterInDatabase(minterData);
        
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("minter_id", minterData.getMinterId().substring(0, 8));
        
        String message = "&aReset minter &7{minter_id}&a to default settings:\n" +
                        "&7- Processing Fee: &e0%\n" +
                        "&7- Output Rate: &e10 coins per ingot\n" +
                        "&7- Perfection Rate: &e0%";
        
        // Apply color codes and send
        message = message.replace("{minter_id}", placeholders.get("minter_id"));
        message = com.shoutspire.economy.utils.MessageUtil.translateColors(message);
        sender.sendMessage(message);
        
        return true;
    }
    
    /**
     * Get the minter the player is currently looking at
     */
    private com.shoutspire.economy.storage.DataManager.PlacedMinterData getMinterPlayerIsLookingAt(Player player) {
        Block targetBlock = player.getTargetBlockExact(5);
        if (targetBlock == null) {
            return null;
        }
        
        Location location = targetBlock.getLocation();
        return plugin.getDataManager().getPlacedMinter(location);
    }
    
    /**
     * Update minter data in database
     */
    private void updateMinterInDatabase(com.shoutspire.economy.storage.DataManager.PlacedMinterData minterData) {
        // Update the database with new minter settings
        String query = """
            UPDATE placed_minters 
            SET processing_fee = ?, output_rate = ?, perfection_rate = ? 
            WHERE minter_id = ?
        """;
        
        try {
            // Don't use try-with-resources on the shared connection!
            var connection = plugin.getDataManager().getConnection();
            try (var stmt = connection.prepareStatement(query)) {
                stmt.setDouble(1, minterData.getProcessingFee());
                stmt.setInt(2, minterData.getOutputRate());
                stmt.setDouble(3, minterData.getPerfectionRate());
                stmt.setString(4, minterData.getMinterId());
                
                stmt.executeUpdate();
            }
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to update minter in database: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Get player name by UUID with fallback
     */
    private String getPlayerName(UUID playerId) {
        if (playerId == null) {
            return "Unknown";
        }
        
        Player player = plugin.getServer().getPlayer(playerId);
        if (player != null) {
            return player.getName();
        }
        
        org.bukkit.OfflinePlayer offlinePlayer = plugin.getServer().getOfflinePlayer(playerId);
        String name = offlinePlayer.getName();
        return name != null ? name : "Unknown";
    }
    
    /**
     * Format timestamp for display
     */
    private String formatTimestamp(long timestamp) {
        if (timestamp == 0) {
            return "Never";
        }
        
        long now = System.currentTimeMillis();
        long diff = now - timestamp;
        
        if (diff < 60000) { // Less than 1 minute
            return "Just now";
        } else if (diff < 3600000) { // Less than 1 hour
            return (diff / 60000) + " minutes ago";
        } else if (diff < 86400000) { // Less than 1 day
            return (diff / 3600000) + " hours ago";
        } else {
            return (diff / 86400000) + " days ago";
        }
    }
}
