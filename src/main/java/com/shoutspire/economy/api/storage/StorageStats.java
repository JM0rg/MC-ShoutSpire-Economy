package com.shoutspire.economy.api.storage;

import java.time.Instant;

/**
 * Immutable statistics object for storage operations.
 * Provides insights into storage performance and health.
 * 
 * Enterprise Pattern: Value Object + Metrics
 */
public final class StorageStats {
    
    private final long totalPlayers;
    private final long totalTransactions;
    private final double averageResponseTime;
    private final long cacheHits;
    private final long cacheMisses;
    private final Instant lastBackup;
    private final boolean healthy;
    private final String storageType;
    
    private StorageStats(Builder builder) {
        this.totalPlayers = builder.totalPlayers;
        this.totalTransactions = builder.totalTransactions;
        this.averageResponseTime = builder.averageResponseTime;
        this.cacheHits = builder.cacheHits;
        this.cacheMisses = builder.cacheMisses;
        this.lastBackup = builder.lastBackup;
        this.healthy = builder.healthy;
        this.storageType = builder.storageType;
    }
    
    // Getters
    public long getTotalPlayers() { return totalPlayers; }
    public long getTotalTransactions() { return totalTransactions; }
    public double getAverageResponseTime() { return averageResponseTime; }
    public long getCacheHits() { return cacheHits; }
    public long getCacheMisses() { return cacheMisses; }
    public Instant getLastBackup() { return lastBackup; }
    public boolean isHealthy() { return healthy; }
    public String getStorageType() { return storageType; }
    
    /**
     * Calculate cache hit ratio
     * @return Cache hit ratio (0.0 to 1.0)
     */
    public double getCacheHitRatio() {
        long total = cacheHits + cacheMisses;
        return total > 0 ? (double) cacheHits / total : 0.0;
    }
    
    @Override
    public String toString() {
        return String.format("StorageStats{type=%s, players=%d, transactions=%d, avgResponse=%.2fms, cacheRatio=%.2f%%, healthy=%s}",
                storageType, totalPlayers, totalTransactions, averageResponseTime, getCacheHitRatio() * 100, healthy);
    }
    
    /**
     * Builder for StorageStats
     */
    public static class Builder {
        private long totalPlayers;
        private long totalTransactions;
        private double averageResponseTime;
        private long cacheHits;
        private long cacheMisses;
        private Instant lastBackup;
        private boolean healthy = true;
        private String storageType = "Unknown";
        
        public Builder totalPlayers(long totalPlayers) {
            this.totalPlayers = totalPlayers;
            return this;
        }
        
        public Builder totalTransactions(long totalTransactions) {
            this.totalTransactions = totalTransactions;
            return this;
        }
        
        public Builder averageResponseTime(double averageResponseTime) {
            this.averageResponseTime = averageResponseTime;
            return this;
        }
        
        public Builder cacheHits(long cacheHits) {
            this.cacheHits = cacheHits;
            return this;
        }
        
        public Builder cacheMisses(long cacheMisses) {
            this.cacheMisses = cacheMisses;
            return this;
        }
        
        public Builder lastBackup(Instant lastBackup) {
            this.lastBackup = lastBackup;
            return this;
        }
        
        public Builder healthy(boolean healthy) {
            this.healthy = healthy;
            return this;
        }
        
        public Builder storageType(String storageType) {
            this.storageType = storageType;
            return this;
        }
        
        public StorageStats build() {
            return new StorageStats(this);
        }
    }
}
