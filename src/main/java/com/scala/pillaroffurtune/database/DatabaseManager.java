package com.scala.pillaroffurtune.database;

import com.scala.pillaroffurtune.PillarOfFortune;
import com.scala.pillaroffurtune.data.PlayerData;

import java.io.File;
import java.sql.*;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class DatabaseManager {
    
    private final PillarOfFortune plugin;
    private Connection connection;
    
    public DatabaseManager(PillarOfFortune plugin) {
        this.plugin = plugin;
    }
    
    public void initialize() {
        try {
            setupDatabase();
            createTables();
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to initialize database: " + e.getMessage());
        }
    }
    
    private void setupDatabase() throws SQLException {
        String databaseType = plugin.getConfigManager().getDatabaseType();
        
        if (databaseType.equalsIgnoreCase("SQLITE")) {
            setupSQLite();
        } else if (databaseType.equalsIgnoreCase("MYSQL")) {
            setupMySQL();
        } else {
            throw new SQLException("Unsupported database type: " + databaseType);
        }
    }
    
    private void setupSQLite() throws SQLException {
        File dataFolder = plugin.getDataFolder();
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }
        
        String databaseFile = plugin.getConfigManager().getDatabaseFile();
        String url = "jdbc:sqlite:" + new File(dataFolder, databaseFile).getAbsolutePath();
        
        connection = DriverManager.getConnection(url);
        plugin.getLogger().info("Connected to SQLite database");
    }
    
    private void setupMySQL() throws SQLException {
        String host = plugin.getConfig().getString("database.mysql.host", "localhost");
        int port = plugin.getConfig().getInt("database.mysql.port", 3306);
        String database = plugin.getConfig().getString("database.mysql.database", "pillaroffurtune");
        String username = plugin.getConfig().getString("database.mysql.username", "root");
        String password = plugin.getConfig().getString("database.mysql.password", "password");
        
        String url = String.format("jdbc:mysql://%s:%d/%s?useSSL=false&serverTimezone=UTC", 
            host, port, database);
        
        connection = DriverManager.getConnection(url, username, password);
        plugin.getLogger().info("Connected to MySQL database");
    }
    
    private void createTables() throws SQLException {
        String createPlayerDataTable = """
            CREATE TABLE IF NOT EXISTS player_data (
                uuid VARCHAR(36) PRIMARY KEY,
                wins INTEGER DEFAULT 0,
                losses INTEGER DEFAULT 0,
                level INTEGER DEFAULT 1,
                experience INTEGER DEFAULT 0,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
        """;
        
        try (Statement statement = connection.createStatement()) {
            statement.execute(createPlayerDataTable);
        }
        
        plugin.getLogger().info("Database tables created successfully");
    }
    
    public CompletableFuture<PlayerData> loadPlayerData(UUID playerId) {
        return CompletableFuture.supplyAsync(() -> {
            String query = "SELECT * FROM player_data WHERE uuid = ?";
            
            try (PreparedStatement statement = connection.prepareStatement(query)) {
                statement.setString(1, playerId.toString());
                
                try (ResultSet resultSet = statement.executeQuery()) {
                    if (resultSet.next()) {
                        PlayerData data = new PlayerData(playerId);
                        data.setWins(resultSet.getInt("wins"));
                        data.setLosses(resultSet.getInt("losses"));
                        data.setLevel(resultSet.getInt("level"));
                        data.setExperience(resultSet.getInt("experience"));
                        return data;
                    } else {
                        // Create new player data
                        PlayerData data = new PlayerData(playerId);
                        savePlayerData(data);
                        return data;
                    }
                }
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to load player data for " + playerId + ": " + e.getMessage());
                return new PlayerData(playerId);
            }
        });
    }
    
    public CompletableFuture<Void> savePlayerData(PlayerData playerData) {
        return CompletableFuture.runAsync(() -> {
            String query = """
                INSERT OR REPLACE INTO player_data (uuid, wins, losses, level, experience, updated_at)
                VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
            """;
            
            // For MySQL, use ON DUPLICATE KEY UPDATE instead
            if (plugin.getConfigManager().getDatabaseType().equalsIgnoreCase("MYSQL")) {
                query = """
                    INSERT INTO player_data (uuid, wins, losses, level, experience, updated_at)
                    VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
                    ON DUPLICATE KEY UPDATE
                    wins = VALUES(wins),
                    losses = VALUES(losses),
                    level = VALUES(level),
                    experience = VALUES(experience),
                    updated_at = CURRENT_TIMESTAMP
                """;
            }
            
            try (PreparedStatement statement = connection.prepareStatement(query)) {
                statement.setString(1, playerData.getPlayerId().toString());
                statement.setInt(2, playerData.getWins());
                statement.setInt(3, playerData.getLosses());
                statement.setInt(4, playerData.getLevel());
                statement.setInt(5, playerData.getExperience());
                
                statement.executeUpdate();
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to save player data for " + 
                    playerData.getPlayerId() + ": " + e.getMessage());
            }
        });
    }
    
    public void close() {
        if (connection != null) {
            try {
                connection.close();
                plugin.getLogger().info("Database connection closed");
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to close database connection: " + e.getMessage());
            }
        }
    }
}
