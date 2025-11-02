package com.scala.pillaroffurtune.config;

import com.scala.pillaroffurtune.PillarOfFortune;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;
import java.util.stream.Collectors;

public class ConfigManager {
    
    private final PillarOfFortune plugin;
    private FileConfiguration config;
    
    public ConfigManager(PillarOfFortune plugin) {
        this.plugin = plugin;
    }
    
    public void loadConfig() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        this.config = plugin.getConfig();
    }
    
    public void reloadConfig() {
        plugin.reloadConfig();
        this.config = plugin.getConfig();
    }
    
    public FileConfiguration getConfig() {
        return config;
    }
    
    // Server Settings
    public String getServerIP() {
        return config.getString("server.ip", "play.yourserver.com");
    }
    
    public String getServerName() {
        return config.getString("server.name", "PillarOfFortune Server");
    }
    
    // Lobby Settings
    public Location getLobbyLocation() {
        String worldName = config.getString("lobby.world", "world");
        double x = config.getDouble("lobby.x", 0.5);
        double y = config.getDouble("lobby.y", 100.0);
        double z = config.getDouble("lobby.z", 0.5);
        float yaw = (float) config.getDouble("lobby.yaw", 0.0);
        float pitch = (float) config.getDouble("lobby.pitch", 0.0);
        
        return new Location(plugin.getServer().getWorld(worldName), x, y, z, yaw, pitch);
    }
    
    public void setLobbyLocation(Location location) {
        config.set("lobby.world", location.getWorld().getName());
        config.set("lobby.x", location.getX());
        config.set("lobby.y", location.getY());
        config.set("lobby.z", location.getZ());
        config.set("lobby.yaw", location.getYaw());
        config.set("lobby.pitch", location.getPitch());
        plugin.saveConfig();
    }
    
    // Game Settings
    public int getMinPlayers(String mode) {
        return config.getInt("game.min-players." + mode.toLowerCase(), 2);
    }
    
    public int getMaxPlayers(String mode) {
        return config.getInt("game.max-players." + mode.toLowerCase(), 16);
    }
    
    public int getItemGiveInterval() {
        return config.getInt("game.item-give-interval", 10);
    }
    
    public int getWinnerDisplayTime() {
        return config.getInt("game.winner-display-time", 10);
    }
    
    public int getPillarHeight() {
        return config.getInt("game.pillar.height", 100);
    }
    
    public int getPillarDistance() {
        return config.getInt("game.pillar.distance", 50);
    }
    
    public boolean isDebugEnabled() {
        return config.getBoolean("debug.enabled", false);
    }
    
    public String getLanguage() {
        return config.getString("language", "en");
    }
    
    public String getDatabaseType() {
        return config.getString("database.type", "SQLITE");
    }
    
    public Material getPillarMaterial() {
        String materialName = config.getString("game.pillar.material", "BEDROCK");
        try {
            return Material.valueOf(materialName);
        } catch (IllegalArgumentException e) {
            return Material.BEDROCK;
        }
    }
    
    public boolean isWaitingAreaEnabled() {
        return config.getBoolean("game.waiting-area.enabled", true);
    }
    
    public Material getWaitingAreaMaterial() {
        String materialName = config.getString("game.waiting-area.material", "GLASS");
        try {
            return Material.valueOf(materialName);
        } catch (IllegalArgumentException e) {
            return Material.GLASS;
        }
    }
    
    public int getWaitingAreaSize() {
        return config.getInt("game.waiting-area.size", 20);
    }
    
    // Scoreboard Settings
    public String getScoreboardTitle() {
        return ChatColor.translateAlternateColorCodes('&', 
            config.getString("scoreboard.title", "&6&lPILLAR OF FORTUNE"));
    }
    
    public List<String> getScoreboardLines() {
        return config.getStringList("scoreboard.lines").stream()
            .map(line -> ChatColor.translateAlternateColorCodes('&', line))
            .collect(Collectors.toList());
    }
    
    // Messages - Now delegated to LanguageManager
    public String getMessage(String key) {
        // For backward compatibility, check if plugin has language manager
        if (plugin.getLanguageManager() != null) {
            return plugin.getLanguageManager().getMessage(key);
        }
        // Fallback to config messages
        String message = config.getString("messages." + key, "Message not found: " + key);
        return ChatColor.translateAlternateColorCodes('&', message);
    }
    
    public String getMessage(String key, String... replacements) {
        // For backward compatibility, check if plugin has language manager
        if (plugin.getLanguageManager() != null) {
            return plugin.getLanguageManager().getMessageWithReplacements(key, replacements);
        }
        // Fallback to config messages with placeholder replacement
        String message = config.getString("messages." + key, "Message not found: " + key);
        message = ChatColor.translateAlternateColorCodes('&', message);
        
        // Replace placeholders {0}, {1}, {2}, etc.
        for (int i = 0; i < replacements.length; i++) {
            String placeholder = "{" + i + "}";
            String replacement = replacements[i];
            message = message.replace(placeholder, replacement);
        }
        
        return message;
    }
    
    public String getPrefix() {
        return getMessage("prefix");
    }
    
    // Chat Settings
    public boolean shouldShowLuckPermsPrefix() {
        return config.getBoolean("chat.show-luckperms-prefix", true);
    }
    
    // Items
    public List<String> getRandomItems() {
        return config.getStringList("items.random-items");
    }
    
    public String getLobbyBedName() {
        // Use language manager if available, otherwise fallback to config
        if (plugin.getLanguageManager() != null) {
            return plugin.getLanguageManager().getMessage("return-to-lobby");
        }
        return ChatColor.translateAlternateColorCodes('&', 
            config.getString("items.lobby-bed.name", "&cReturn to Lobby"));
    }
    
    public List<String> getLobbyBedLore() {
        // Use language manager if available, otherwise fallback to config
        if (plugin.getLanguageManager() != null) {
            return java.util.Arrays.asList(plugin.getLanguageManager().getMessage("return-to-lobby-lore"));
        }
        return config.getStringList("items.lobby-bed.lore").stream()
            .map(line -> ChatColor.translateAlternateColorCodes('&', line))
            .collect(Collectors.toList());
    }
    
    // Database Settings
    public String getDatabaseFile() {
        return config.getString("database.file", "pillaroffurtune.db");
    }
}
