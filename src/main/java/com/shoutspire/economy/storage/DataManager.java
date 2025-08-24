package com.shoutspire.economy.storage;

import com.shoutspire.economy.ShoutSpireEconomy;
import org.bukkit.Location;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages data storage for the economy system
 */
public class DataManager {
    
    private final ShoutSpireEconomy plugin;
    private Connection connection;
    private final Map<UUID, Double> playerBalances = new ConcurrentHashMap<>();
    private final Map<Location, MinterData> legacyMinters = new ConcurrentHashMap<>();
    private final Map<Location, PlacedMinterData> placedMinters = new ConcurrentHashMap<>();
    private final Map<String, PlacedMinterData> mintersByUuid = new ConcurrentHashMap<>();
    
    public DataManager(ShoutSpireEconomy plugin) {
        this.plugin = plugin;
        initializeDatabase();
        loadAllData();
        startAutoSaveTask();
    }
    
    /**
     * Initialize the database connection and create tables
     */
    private void initializeDatabase() {
        try {
            String dbType = plugin.getConfig().getString("database.type", "SQLITE").toUpperCase();
            
            if (dbType.equals("SQLITE")) {
                setupSQLite();
            } else if (dbType.equals("MYSQL")) {
                setupMySQL();
            } else {
                plugin.getLogger().warning("Unknown database type: " + dbType + ". Using SQLite instead.");
                setupSQLite();
            }
            
            createTables();
            plugin.getLogger().info("Database initialized successfully using " + dbType);
            
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to initialize database: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Setup SQLite database
     */
    private void setupSQLite() throws SQLException {
        String fileName = plugin.getConfig().getString("database.sqlite-file", "economy.db");
        File dbFile = new File(plugin.getDataFolder(), fileName);
        
        // Create plugin data folder if it doesn't exist
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }
        
        String url = "jdbc:sqlite:" + dbFile.getAbsolutePath();
        connection = DriverManager.getConnection(url);
    }
    
    /**
     * Setup MySQL database
     */
    private void setupMySQL() throws SQLException {
        String host = plugin.getConfig().getString("database.mysql.host", "localhost");
        int port = plugin.getConfig().getInt("database.mysql.port", 3306);
        String database = plugin.getConfig().getString("database.mysql.database", "shoutspire_economy");
        String username = plugin.getConfig().getString("database.mysql.username", "username");
        String password = plugin.getConfig().getString("database.mysql.password", "password");
        boolean ssl = plugin.getConfig().getBoolean("database.mysql.ssl", false);
        
        String url = String.format("jdbc:mysql://%s:%d/%s?useSSL=%s", host, port, database, ssl);
        connection = DriverManager.getConnection(url, username, password);
    }
    
    /**
     * Create necessary database tables
     */
    private void createTables() throws SQLException {
        // Player balances table
        String createBalancesTable = """
            CREATE TABLE IF NOT EXISTS player_balances (
                uuid VARCHAR(36) PRIMARY KEY,
                balance DECIMAL(15,2) NOT NULL DEFAULT 0.00,
                last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
        """;
        
        // Placed minters table (new system)
        String createPlacedMintersTable = """
            CREATE TABLE IF NOT EXISTS placed_minters (
                minter_id VARCHAR(36) PRIMARY KEY,
                world VARCHAR(255) NOT NULL,
                x INTEGER NOT NULL,
                y INTEGER NOT NULL,
                z INTEGER NOT NULL,
                owner_uuid VARCHAR(36) NOT NULL,
                processing_fee DECIMAL(5,2) DEFAULT 0.00,
                output_rate INTEGER DEFAULT 10,
                perfection_rate DECIMAL(5,2) DEFAULT 0.00,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                last_used TIMESTAMP NULL,
                UNIQUE(world, x, y, z)
            )
        """;
        
        // Legacy minters table (for migration)
        String createLegacyMintersTable = """
            CREATE TABLE IF NOT EXISTS legacy_minters (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                world VARCHAR(255) NOT NULL,
                x INTEGER NOT NULL,
                y INTEGER NOT NULL,
                z INTEGER NOT NULL,
                owner_uuid VARCHAR(36),
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                migrated BOOLEAN DEFAULT FALSE,
                UNIQUE(world, x, y, z)
            )
        """;
        
        try (Statement stmt = connection.createStatement()) {
            stmt.execute(createBalancesTable);
            stmt.execute(createPlacedMintersTable);
            stmt.execute(createLegacyMintersTable);
        }
        
        // Run database migrations
        runMigrations();
    }
    
    /**
     * Run database migrations to handle schema changes
     */
    private void runMigrations() throws SQLException {
        // Migration 1: Rename lucky_mint_rate to perfection_rate
        migrateLuckyMintToPerfection();
    }
    
    /**
     * Migrate lucky_mint_rate column to perfection_rate
     */
    private void migrateLuckyMintToPerfection() throws SQLException {
        try {
            // Check if placed_minters table exists first
            var meta = connection.getMetaData();
            var tables = meta.getTables(null, null, "placed_minters", null);
            
            if (!tables.next()) {
                plugin.getLogger().info("No existing placed_minters table found, skipping migration");
                return;
            }
            
            // Check if the old column exists
            var columns = meta.getColumns(null, null, "placed_minters", "lucky_mint_rate");
            
            if (columns.next()) {
                plugin.getLogger().info("Migrating lucky_mint_rate column to perfection_rate...");
                
                // For SQLite, we need to recreate the table
                if (connection.getMetaData().getDatabaseProductName().toLowerCase().contains("sqlite")) {
                    migrateSQLiteLuckyToPerfection();
                } else {
                    // For MySQL, we can rename the column directly
                    try (var stmt = connection.createStatement()) {
                        stmt.execute("ALTER TABLE placed_minters CHANGE lucky_mint_rate perfection_rate DECIMAL(5,2) DEFAULT 0.00");
                    }
                }
                
                plugin.getLogger().info("Successfully migrated lucky_mint_rate to perfection_rate");
            } else {
                // Check if perfection_rate already exists (new installation or already migrated)
                var newColumns = meta.getColumns(null, null, "placed_minters", "perfection_rate");
                if (newColumns.next()) {
                    plugin.getLogger().info("Database already has perfection_rate column, no migration needed");
                } else {
                    plugin.getLogger().info("No lucky_mint_rate column found, assuming new installation");
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("Migration check failed: " + e.getMessage());
            // Don't rethrow - let the plugin continue with fresh tables
        }
    }
    
    /**
     * Handle SQLite migration by recreating table
     */
    private void migrateSQLiteLuckyToPerfection() throws SQLException {
        // Create temporary table with new schema
        String createTempTable = """
            CREATE TABLE placed_minters_temp (
                minter_id VARCHAR(36) PRIMARY KEY,
                world VARCHAR(255) NOT NULL,
                x INTEGER NOT NULL,
                y INTEGER NOT NULL,
                z INTEGER NOT NULL,
                owner_uuid VARCHAR(36) NOT NULL,
                processing_fee DECIMAL(5,2) DEFAULT 0.00,
                output_rate INTEGER DEFAULT 10,
                perfection_rate DECIMAL(5,2) DEFAULT 0.00,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                last_used TIMESTAMP NULL,
                UNIQUE(world, x, y, z)
            )
        """;
        
        try (var stmt = connection.createStatement()) {
            // Create temp table
            stmt.execute(createTempTable);
            
            // Copy data with column rename
            stmt.execute("""
                INSERT INTO placed_minters_temp 
                (minter_id, world, x, y, z, owner_uuid, processing_fee, output_rate, perfection_rate, created_at, last_used)
                SELECT minter_id, world, x, y, z, owner_uuid, processing_fee, output_rate, lucky_mint_rate, created_at, last_used
                FROM placed_minters
            """);
            
            // Drop old table
            stmt.execute("DROP TABLE placed_minters");
            
            // Rename temp table
            stmt.execute("ALTER TABLE placed_minters_temp RENAME TO placed_minters");
        }
    }
    
    /**
     * Load all data from database into memory
     */
    private void loadAllData() {
        loadPlayerBalances();
        loadLegacyMinters();
        
        // Only load placed minters if the table exists and has the correct schema
        try {
            loadPlacedMinters();
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to load placed minters, this is normal for new installations: " + e.getMessage());
            // Initialize empty collections for new installations
            placedMinters.clear();
            mintersByUuid.clear();
        }
    }
    
    /**
     * Load player balances from database
     */
    private void loadPlayerBalances() {
        String query = "SELECT uuid, balance FROM player_balances";
        
        try (PreparedStatement stmt = connection.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {
            
            int count = 0;
            while (rs.next()) {
                UUID uuid = UUID.fromString(rs.getString("uuid"));
                double balance = rs.getDouble("balance");
                playerBalances.put(uuid, balance);
                count++;
            }
            
            plugin.getLogger().info("Loaded " + count + " player balances from database");
            
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to load player balances: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Load legacy minters from database (for migration)
     */
    private void loadLegacyMinters() {
        String query = """
            SELECT id, world, x, y, z, owner_uuid, created_at 
            FROM legacy_minters
            WHERE migrated = FALSE
        """;
        
        try (PreparedStatement stmt = connection.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {
            
            int count = 0;
            while (rs.next()) {
                int id = rs.getInt("id");
                String world = rs.getString("world");
                int x = rs.getInt("x");
                int y = rs.getInt("y");
                int z = rs.getInt("z");
                String ownerUuidStr = rs.getString("owner_uuid");
                Timestamp createdAt = rs.getTimestamp("created_at");
                
                UUID ownerUuid = ownerUuidStr != null ? UUID.fromString(ownerUuidStr) : null;
                Location location = new Location(plugin.getServer().getWorld(world), x, y, z);
                
                MinterData minterData = new MinterData(id, location, ownerUuid, createdAt.getTime());
                legacyMinters.put(location, minterData);
                count++;
            }
            
            plugin.getLogger().info("Loaded " + count + " legacy minters from database");
            
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to load legacy minters: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Load placed minters from database
     */
    private void loadPlacedMinters() {
        String query = """
            SELECT minter_id, world, x, y, z, owner_uuid, processing_fee, 
                   output_rate, perfection_rate, created_at, last_used
            FROM placed_minters
        """;
        
        try (PreparedStatement stmt = connection.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {
            
            int count = 0;
            while (rs.next()) {
                String minterId = rs.getString("minter_id");
                String world = rs.getString("world");
                int x = rs.getInt("x");
                int y = rs.getInt("y");
                int z = rs.getInt("z");
                UUID ownerUuid = UUID.fromString(rs.getString("owner_uuid"));
                double processingFee = rs.getDouble("processing_fee");
                int outputRate = rs.getInt("output_rate");
                double perfectionRate = rs.getDouble("perfection_rate");
                Timestamp createdAt = rs.getTimestamp("created_at");
                Timestamp lastUsed = rs.getTimestamp("last_used");
                
                Location location = new Location(plugin.getServer().getWorld(world), x, y, z);
                
                PlacedMinterData minterData = new PlacedMinterData(
                    minterId, location, ownerUuid, processingFee, outputRate, 
                    perfectionRate, createdAt.getTime(), 
                    lastUsed != null ? lastUsed.getTime() : 0
                );
                
                placedMinters.put(location, minterData);
                mintersByUuid.put(minterId, minterData);
                count++;
            }
            
            plugin.getLogger().info("Loaded " + count + " placed minters from database");
            
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to load placed minters: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Get a player's balance
     */
    public double getBalance(UUID playerUuid) {
        return playerBalances.getOrDefault(playerUuid, 0.0);
    }
    
    /**
     * Set a player's balance
     */
    public void setBalance(UUID playerUuid, double balance) {
        playerBalances.put(playerUuid, Math.max(0, balance));
        savePlayerBalance(playerUuid);
    }
    
    /**
     * Add to a player's balance
     */
    public void addBalance(UUID playerUuid, double amount) {
        double currentBalance = getBalance(playerUuid);
        setBalance(playerUuid, currentBalance + amount);
    }
    
    /**
     * Remove from a player's balance
     */
    public boolean removeBalance(UUID playerUuid, double amount) {
        double currentBalance = getBalance(playerUuid);
        if (currentBalance >= amount) {
            setBalance(playerUuid, currentBalance - amount);
            return true;
        }
        return false;
    }
    
    /**
     * Save a player's balance to database
     */
    private void savePlayerBalance(UUID playerUuid) {
        String query = """
            INSERT OR REPLACE INTO player_balances (uuid, balance, last_updated) 
            VALUES (?, ?, CURRENT_TIMESTAMP)
        """;
        
        try {
            Connection conn = getConnection(); // Use the safe connection getter
            try (PreparedStatement stmt = conn.prepareStatement(query)) {
                stmt.setString(1, playerUuid.toString());
                stmt.setDouble(2, playerBalances.get(playerUuid));
                stmt.executeUpdate();
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to save balance for " + playerUuid + ": " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Add a placed minter at the specified location
     */
    public boolean addPlacedMinter(String minterId, Location location, UUID ownerUuid) {
        if (placedMinters.containsKey(location)) {
            return false; // Minter already exists at this location
        }
        
        String query = """
            INSERT INTO placed_minters (minter_id, world, x, y, z, owner_uuid) 
            VALUES (?, ?, ?, ?, ?, ?)
        """;
        
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setString(1, minterId);
            stmt.setString(2, location.getWorld().getName());
            stmt.setInt(3, location.getBlockX());
            stmt.setInt(4, location.getBlockY());
            stmt.setInt(5, location.getBlockZ());
            stmt.setString(6, ownerUuid.toString());
            
            int affectedRows = stmt.executeUpdate();
            if (affectedRows > 0) {
                PlacedMinterData minterData = new PlacedMinterData(
                    minterId, location, ownerUuid, 0.0, 10, 0.0, 
                    System.currentTimeMillis(), 0
                );
                placedMinters.put(location, minterData);
                mintersByUuid.put(minterId, minterData);
                return true;
            }
            
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to add placed minter: " + e.getMessage());
            e.printStackTrace();
        }
        
        return false;
    }
    
    /**
     * Remove a placed minter at the specified location
     */
    public boolean removePlacedMinter(Location location) {
        PlacedMinterData minterData = placedMinters.get(location);
        if (minterData == null) {
            return false;
        }
        
        String query = "DELETE FROM placed_minters WHERE minter_id = ?";
        
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setString(1, minterData.getMinterId());
            int affectedRows = stmt.executeUpdate();
            
            if (affectedRows > 0) {
                placedMinters.remove(location);
                mintersByUuid.remove(minterData.getMinterId());
                return true;
            }
            
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to remove placed minter: " + e.getMessage());
            e.printStackTrace();
        }
        
        return false;
    }
    
    /**
     * Check if a placed minter exists at the specified location
     */
    public boolean isPlacedMinter(Location location) {
        return placedMinters.containsKey(location);
    }
    
    /**
     * Get placed minter data at the specified location
     */
    public PlacedMinterData getPlacedMinter(Location location) {
        return placedMinters.get(location);
    }
    
    /**
     * Get placed minter data by minter ID
     */
    public PlacedMinterData getPlacedMinterById(String minterId) {
        return mintersByUuid.get(minterId);
    }
    
    /**
     * Get all placed minters
     */
    public Map<Location, PlacedMinterData> getAllPlacedMinters() {
        return new HashMap<>(placedMinters);
    }
    
    /**
     * Update minter usage timestamp
     */
    public void updateMinterUsage(String minterId) {
        PlacedMinterData minterData = mintersByUuid.get(minterId);
        if (minterData != null) {
            minterData.setLastUsed(System.currentTimeMillis());
            
            String query = "UPDATE placed_minters SET last_used = CURRENT_TIMESTAMP WHERE minter_id = ?";
            try {
                Connection conn = getConnection(); // Use the safe connection getter
                try (PreparedStatement stmt = conn.prepareStatement(query)) {
                    stmt.setString(1, minterId);
                    stmt.executeUpdate();
                }
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to update minter usage: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
    
    // Legacy methods for backward compatibility
    public boolean isMinter(Location location) {
        return isPlacedMinter(location) || legacyMinters.containsKey(location);
    }
    
    public boolean removeMinter(Location location) {
        return removePlacedMinter(location);
    }
    
    /**
     * Save all data to database
     */
    public void saveAllData() {
        // Save all player balances
        for (UUID uuid : playerBalances.keySet()) {
            savePlayerBalance(uuid);
        }
        
        plugin.getLogger().info("All economy data saved to database");
    }
    
    /**
     * Start auto-save task
     */
    private void startAutoSaveTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                saveAllData();
            }
        }.runTaskTimerAsynchronously(plugin, 6000L, 6000L); // Save every 5 minutes
    }
    
    /**
     * Get database connection for advanced operations
     * Ensures connection is valid before returning
     */
    public Connection getConnection() {
        try {
            // Check if connection is still valid
            if (connection == null || connection.isClosed()) {
                plugin.getLogger().warning("Database connection was closed, attempting to reconnect...");
                initializeDatabase();
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to check database connection status: " + e.getMessage());
            // Try to reinitialize
            try {
                initializeDatabase();
            } catch (Exception ex) {
                plugin.getLogger().severe("Failed to reinitialize database: " + ex.getMessage());
            }
        }
        return connection;
    }
    
    /**
     * Close database connection
     */
    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to close database connection: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Data class for legacy minter information
     */
    public static class MinterData {
        private final int id;
        private final Location location;
        private final UUID ownerUuid;
        private final long createdAt;
        
        public MinterData(int id, Location location, UUID ownerUuid, long createdAt) {
            this.id = id;
            this.location = location;
            this.ownerUuid = ownerUuid;
            this.createdAt = createdAt;
        }
        
        public int getId() { return id; }
        public Location getLocation() { return location; }
        public UUID getOwnerUuid() { return ownerUuid; }
        public long getCreatedAt() { return createdAt; }
    }
    
    /**
     * Data class for placed minter information (new system)
     */
    public static class PlacedMinterData {
        private final String minterId;
        private final Location location;
        private final UUID ownerUuid;
        private double processingFee;
        private int outputRate;
        private double perfectionRate;
        private final long createdAt;
        private long lastUsed;
        
        public PlacedMinterData(String minterId, Location location, UUID ownerUuid, 
                               double processingFee, int outputRate, double perfectionRate,
                               long createdAt, long lastUsed) {
            this.minterId = minterId;
            this.location = location;
            this.ownerUuid = ownerUuid;
            this.processingFee = processingFee;
            this.outputRate = outputRate;
            this.perfectionRate = perfectionRate;
            this.createdAt = createdAt;
            this.lastUsed = lastUsed;
        }
        
        // Getters
        public String getMinterId() { return minterId; }
        public Location getLocation() { return location; }
        public UUID getOwnerUuid() { return ownerUuid; }
        public double getProcessingFee() { return processingFee; }
        public int getOutputRate() { return outputRate; }
        public double getPerfectionRate() { return perfectionRate; }
        public long getCreatedAt() { return createdAt; }
        public long getLastUsed() { return lastUsed; }
        
        // Setters for configurable properties
        public void setProcessingFee(double processingFee) { this.processingFee = processingFee; }
        public void setOutputRate(int outputRate) { this.outputRate = outputRate; }
        public void setPerfectionRate(double perfectionRate) { this.perfectionRate = perfectionRate; }
        public void setLastUsed(long lastUsed) { this.lastUsed = lastUsed; }
        
        @Override
        public String toString() {
            return "PlacedMinterData{" +
                    "minterId='" + minterId + '\'' +
                    ", location=" + location +
                    ", ownerUuid=" + ownerUuid +
                    ", processingFee=" + processingFee +
                    ", outputRate=" + outputRate +
                    ", perfectionRate=" + perfectionRate +
                    ", createdAt=" + createdAt +
                    ", lastUsed=" + lastUsed +
                    '}';
        }
    }
}
