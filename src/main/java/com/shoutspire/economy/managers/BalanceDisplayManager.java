package com.shoutspire.economy.managers;

import com.shoutspire.economy.ShoutSpireEconomy;
import com.shoutspire.economy.utils.MessageUtil;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Manages the display of player balances using various methods
 */
public class BalanceDisplayManager {
    
    private final ShoutSpireEconomy plugin;
    private final MiniMessage miniMessage;
    private final Map<UUID, BossBar> playerBossBars = new HashMap<>();
    private final Map<UUID, Scoreboard> playerScoreboards = new HashMap<>();
    private BukkitTask updateTask;
    
    public BalanceDisplayManager(ShoutSpireEconomy plugin) {
        this.plugin = plugin;
        this.miniMessage = MiniMessage.miniMessage();
        startUpdateTask();
    }
    
    /**
     * Start the periodic update task
     */
    private void startUpdateTask() {
        long updateInterval = plugin.getConfig().getLong("balance-display.update-interval", 20);
        
        updateTask = new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : plugin.getServer().getOnlinePlayers()) {
                    updateDisplay(player);
                }
            }
        }.runTaskTimer(plugin, 0L, updateInterval);
    }
    
    /**
     * Update the balance display for a specific player
     */
    public void updateDisplay(Player player) {
        String displayType = plugin.getConfig().getString("balance-display.type", "ACTION_BAR").toUpperCase();
        
        switch (displayType) {
            case "ACTION_BAR":
                updateActionBar(player);
                break;
            case "BOSS_BAR":
                updateBossBar(player);
                break;
            case "SCOREBOARD":
                updateScoreboard(player);
                break;
            default:
                plugin.getLogger().warning("Unknown balance display type: " + displayType);
                updateActionBar(player); // Fallback to action bar
                break;
        }
    }
    
    /**
     * Update action bar display
     */
    private void updateActionBar(Player player) {
        double balance = plugin.getEconomyManager().getBalance(player);
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("balance", String.valueOf((int)balance));
        
        MessageUtil.sendActionBar(player, plugin.getConfig(), "balance-display.format", 
            "&6⚜ &e{balance} Gold Coins &6⚜", placeholders);
    }
    
    /**
     * Update boss bar display
     */
    private void updateBossBar(Player player) {
        UUID playerId = player.getUniqueId();
        double balance = plugin.getEconomyManager().getBalance(player);
        
        // Get or create boss bar
        BossBar bossBar = playerBossBars.get(playerId);
        if (bossBar == null) {
            bossBar = createBossBar(player);
            playerBossBars.put(playerId, bossBar);
            player.showBossBar(bossBar);
        }
        
        // Update boss bar content
        String format = plugin.getConfig().getString("balance-display.format", "§6⚜ §e{balance} Gold Coins §6⚜");
        String message = format.replace("{balance}", String.valueOf((int)balance));
        Component title = miniMessage.deserialize(message);
        bossBar.name(title);
        
        // Update progress if enabled
        boolean showProgress = plugin.getConfig().getBoolean("balance-display.boss-bar.show-progress", false);
        if (showProgress) {
            double maxBalance = plugin.getConfig().getDouble("banking.max-balance", 1000000);
            float progress = Math.min(1.0f, (float) (balance / maxBalance));
            bossBar.progress(progress);
        }
    }
    
    /**
     * Create a new boss bar for a player
     */
    private BossBar createBossBar(Player player) {
        String colorName = plugin.getConfig().getString("balance-display.boss-bar.color", "YELLOW").toUpperCase();
        String styleName = plugin.getConfig().getString("balance-display.boss-bar.style", "SOLID").toUpperCase();
        
        BossBar.Color color;
        try {
            color = BossBar.Color.valueOf(colorName);
        } catch (IllegalArgumentException e) {
            color = BossBar.Color.YELLOW;
            plugin.getLogger().warning("Invalid boss bar color: " + colorName + ". Using YELLOW instead.");
        }
        
        BossBar.Overlay overlay;
        try {
            overlay = BossBar.Overlay.valueOf(styleName);
        } catch (IllegalArgumentException e) {
            overlay = BossBar.Overlay.PROGRESS;
            plugin.getLogger().warning("Invalid boss bar style: " + styleName + ". Using PROGRESS instead.");
        }
        
        return BossBar.bossBar(Component.empty(), 1.0f, color, overlay);
    }
    
    /**
     * Update scoreboard display
     */
    private void updateScoreboard(Player player) {
        UUID playerId = player.getUniqueId();
        double balance = plugin.getEconomyManager().getBalance(player);
        
        // Get or create scoreboard
        Scoreboard scoreboard = playerScoreboards.get(playerId);
        if (scoreboard == null) {
            scoreboard = plugin.getServer().getScoreboardManager().getNewScoreboard();
            playerScoreboards.put(playerId, scoreboard);
            player.setScoreboard(scoreboard);
        }
        
        // Clear existing objective
        Objective objective = scoreboard.getObjective("economy");
        if (objective != null) {
            objective.unregister();
        }
        
        // Create new objective
        String title = plugin.getConfig().getString("balance-display.scoreboard.title", "&6&lShoutSpire Economy");
        Component titleComponent = miniMessage.deserialize(title);
        objective = scoreboard.registerNewObjective("economy", Criteria.DUMMY, titleComponent);
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        
        // Add lines
        List<String> lines = plugin.getConfig().getStringList("balance-display.scoreboard.lines");
        int score = lines.size();
        
        for (String line : lines) {
            String processedLine = line.replace("{balance}", String.valueOf((int)balance))
                                     .replace("{currency}", plugin.getEconomyManager().formatBalance(balance));
            Component lineComponent = miniMessage.deserialize(processedLine);
            objective.getScore(lineComponent.toString()).setScore(score--);
        }
    }
    
    /**
     * Remove display elements when player leaves
     */
    public void removeDisplay(Player player) {
        UUID playerId = player.getUniqueId();
        
        // Remove boss bar
        BossBar bossBar = playerBossBars.remove(playerId);
        if (bossBar != null) {
            player.hideBossBar(bossBar);
        }
        
        // Remove scoreboard
        playerScoreboards.remove(playerId);
    }
    
    /**
     * Shutdown the display manager
     */
    public void shutdown() {
        // Cancel update task
        if (updateTask != null) {
            updateTask.cancel();
        }
        
        // Remove all boss bars
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            removeDisplay(player);
        }
        
        playerBossBars.clear();
        playerScoreboards.clear();
    }
    
    /**
     * Reload display settings
     */
    public void reload() {
        shutdown();
        startUpdateTask();
        
        // Update all online players
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            updateDisplay(player);
        }
    }
}
