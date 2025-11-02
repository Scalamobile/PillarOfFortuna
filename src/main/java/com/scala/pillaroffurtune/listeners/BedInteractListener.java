package com.scala.pillaroffurtune.listeners;

import com.scala.pillaroffurtune.PillarOfFortune;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.ItemStack;

public class BedInteractListener implements Listener {
    
    private final PillarOfFortune plugin;
    
    public BedInteractListener(PillarOfFortune plugin) {
        this.plugin = plugin;
    }
    
    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        
        // Check if player right-clicked with a red bed
        if (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            if (item != null && item.getType() == Material.RED_BED) {
                
                // Check if player is in a game
                if (plugin.getGameManager().isInGame(player)) {
                    // Set survival mode before leaving
                    player.setGameMode(org.bukkit.GameMode.SURVIVAL);
                    
                    // Teleport to lobby
                    player.teleport(plugin.getConfigManager().getLobbyLocation());
                    
                    // Leave the game
                    plugin.getGameManager().leaveGame(player);
                    player.sendMessage(plugin.getConfigManager().getPrefix() + "§cYou left the game!");
                    
                    // Remove the bed from inventory
                    if (item.getAmount() > 1) {
                        item.setAmount(item.getAmount() - 1);
                    } else {
                        player.getInventory().remove(item);
                    }
                    
                    event.setCancelled(true);
                }
            }
        }
    }
}
