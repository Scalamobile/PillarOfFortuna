package com.scala.pillaroffurtune.listeners;

import com.scala.pillaroffurtune.PillarOfFortune;
import com.scala.pillaroffurtune.data.PlayerData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

public class ChatListener implements Listener {
    
    private final PillarOfFortune plugin;
    
    public ChatListener(PillarOfFortune plugin) {
        this.plugin = plugin;
    }
    
    @EventHandler
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        PlayerData playerData = plugin.getGameManager().getPlayerData(player);
        
        // Get level and use single star for all levels
        int level = playerData.getLevel();
        String star = "⭐";
        
        // Format: [<livello><stella>] <player>: <message>
        String levelDisplay = "[" + level + star + "]";
        
        // Check if LuckPerms prefix should be shown
        boolean showLuckPermsPrefix = plugin.getConfigManager().getConfig().getBoolean("chat.show-luckperms-prefix", true);
        if (showLuckPermsPrefix) {
            // Try to use PlaceholderAPI with LuckPerms
            String prefix = "";
            try {
                // Check if both PlaceholderAPI and LuckPerms are available
                if (plugin.getServer().getPluginManager().getPlugin("PlaceholderAPI") != null &&
                    plugin.getServer().getPluginManager().getPlugin("LuckPerms") != null) {
                    
                    // Try multiple LuckPerms placeholders
                    prefix = me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, "%luckperms_prefix%");
                    if (prefix == null || prefix.equals("%luckperms_prefix%")) {
                        // Try alternative placeholder
                        prefix = me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, "%vault_prefix%");
                        if (prefix == null || prefix.equals("%vault_prefix%")) {
                            prefix = ""; // No prefix found
                        }
                    }
                    
                    // Debug log
                    plugin.getLogger().info("PlaceholderAPI result for " + player.getName() + ": '" + prefix + "'");
                    
                } else {
                    // Log which plugins are missing
                    boolean hasPlaceholderAPI = plugin.getServer().getPluginManager().getPlugin("PlaceholderAPI") != null;
                    boolean hasLuckPerms = plugin.getServer().getPluginManager().getPlugin("LuckPerms") != null;
                    
                    plugin.getLogger().warning("Missing plugins for chat prefixes:");
                    plugin.getLogger().warning("- PlaceholderAPI: " + (hasPlaceholderAPI ? "✓" : "✗"));
                    plugin.getLogger().warning("- LuckPerms: " + (hasLuckPerms ? "✓" : "✗"));
                }
            } catch (Exception e) {
                // PlaceholderAPI not available or error occurred
                plugin.getLogger().warning("Error processing chat prefix: " + e.getMessage());
                prefix = "";
            }
            levelDisplay += prefix;
        }
        
        // Set the new format - %1$s = player name, %2$s = message
        String format = levelDisplay + " %1$s: %2$s";
        event.setFormat(format);
    }
}
