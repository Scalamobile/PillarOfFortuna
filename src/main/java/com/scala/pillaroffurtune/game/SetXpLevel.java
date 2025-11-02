package com.scala.pillaroffurtune.game;

import com.scala.pillaroffurtune.PillarOfFortune;
import com.scala.pillaroffurtune.data.PlayerData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class SetXpLevel implements Listener {
    private final PillarOfFortune plugin;
    
    public SetXpLevel(PillarOfFortune plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        
        // Get player data asynchronously and set XP on main thread
        plugin.getDatabaseManager().loadPlayerData(player.getUniqueId()).thenAccept(playerData -> {
            if (playerData != null) {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    // Set Minecraft level to player's POF level
                    player.setLevel(playerData.getLevel());
                    // Set XP bar to match level (0-1 range, where 1 = full bar)
                    player.setExp(0.0f);
                });
            }
        });
    }
}
