package com.scala.pillaroffurtune.listeners;

import com.scala.pillaroffurtune.PillarOfFortune;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.ItemStack;

public class SpawnEggListener implements Listener {
    
    private final PillarOfFortune plugin;
    
    public SpawnEggListener(PillarOfFortune plugin) {
        this.plugin = plugin;
    }
    
    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        
        // Check if player right-clicked with a spawn egg
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK || event.getAction() == Action.RIGHT_CLICK_AIR) {
            if (item != null && item.getType().name().endsWith("_SPAWN_EGG")) {
                
                // Check if player is in a game
                if (plugin.getGameManager().isInGame(player)) {
                    // Allow spawn egg usage in games
                    // The event will proceed normally, allowing mob spawning
                    return;
                }
            }
        }
    }
}
