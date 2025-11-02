package com.scala.pillaroffurtune.scoreboard;

import com.scala.pillaroffurtune.PillarOfFortune;
import com.scala.pillaroffurtune.data.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ScoreboardManager {
    
    private final PillarOfFortune plugin;
    private final Map<Player, Scoreboard> playerScoreboards;
    
    public ScoreboardManager(PillarOfFortune plugin) {
        this.plugin = plugin;
        this.playerScoreboards = new HashMap<>();
    }
    
    public void createScoreboard(Player player) {
        org.bukkit.scoreboard.ScoreboardManager manager = Bukkit.getScoreboardManager();
        Scoreboard scoreboard = manager.getNewScoreboard();
        
        Objective objective = scoreboard.registerNewObjective("pillaroffurtune", Criteria.DUMMY, 
            plugin.getConfigManager().getScoreboardTitle());
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        
        updateScoreboard(player, scoreboard, objective);
        
        player.setScoreboard(scoreboard);
        playerScoreboards.put(player, scoreboard);
    }
    
    public void updateScoreboard(Player player) {
        Scoreboard scoreboard = playerScoreboards.get(player);
        if (scoreboard == null) {
            createScoreboard(player);
            return;
        }
        
        Objective objective = scoreboard.getObjective("pillaroffurtune");
        if (objective != null) {
            updateScoreboard(player, scoreboard, objective);
        }
    }
    
    private void updateScoreboard(Player player, Scoreboard scoreboard, Objective objective) {
        // Clear existing scores
        for (String entry : scoreboard.getEntries()) {
            scoreboard.resetScores(entry);
        }
        
        List<String> lines = plugin.getConfigManager().getScoreboardLines();
        PlayerData playerData = plugin.getGameManager().getPlayerData(player);
        
        int score = lines.size();
        for (String line : lines) {
            String processedLine = processPlaceholders(line, player, playerData);
            
            // Handle duplicate lines by adding invisible characters
            while (scoreboard.getEntries().contains(processedLine)) {
                processedLine += "§r";
            }
            
            objective.getScore(processedLine).setScore(score--);
        }
    }
    
    private String processPlaceholders(String line, Player player, PlayerData playerData) {
        String processed = line;
        
        // Replace internal placeholders first
        processed = processed.replace("{player}", player.getName());
        processed = processed.replace("{mode}", getCurrentMode(player));
        
        // Handle null playerData safely
        if (playerData != null) {
            processed = processed.replace("{level}", String.valueOf(playerData.getLevel()));
            processed = processed.replace("{wins}", String.valueOf(playerData.getWins()));
            processed = processed.replace("{losses}", String.valueOf(playerData.getLosses()));
        } else {
            // Use default values if playerData is null
            processed = processed.replace("{level}", "1");
            processed = processed.replace("{wins}", "0");
            processed = processed.replace("{losses}", "0");
        }
        
        processed = processed.replace("{server_ip}", plugin.getConfigManager().getServerIP());
        
        // Process PlaceholderAPI placeholders if available
        if (plugin.getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            try {
                processed = me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, processed);
            } catch (Exception e) {
                plugin.getLogger().warning("Error processing PlaceholderAPI placeholders in scoreboard: " + e.getMessage());
            }
        }
        
        return processed;
    }
    
    private String getCurrentMode(Player player) {
        // Get current game mode from GameManager
        if (plugin.getGameManager().isInGame(player)) {
            return plugin.getGameManager().getPlayerGameMode(player).toString();
        }
        return "Lobby";
    }
    
    public void removeScoreboard(Player player) {
        playerScoreboards.remove(player);
        player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
    }
    
    public void updateAllScoreboards() {
        for (Player player : playerScoreboards.keySet()) {
            updateScoreboard(player);
        }
    }
}
