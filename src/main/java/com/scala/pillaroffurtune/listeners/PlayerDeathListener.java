package com.scala.pillaroffurtune.listeners;

import com.scala.pillaroffurtune.PillarOfFortune;
import com.scala.pillaroffurtune.game.Game;
import com.scala.pillaroffurtune.game.GameState;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.Material;

public class PlayerDeathListener implements Listener {
    
    private final PillarOfFortune plugin;
    
    public PlayerDeathListener(PillarOfFortune plugin) {
        this.plugin = plugin;
    }
    
    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        
        // Check if player is in a game
        if (!plugin.getGameManager().isInGame(player)) {
            return;
        }
        
        // Check if player reached y=0 (fake death) - but not during victory phase
        if (player.getLocation().getY() <= 0) {
            // Find the game to check state
            Game game = plugin.getGameManager().getGames().values().stream()
                .filter(g -> g.getPlayers().contains(player))
                .findFirst()
                .orElse(null);
                
            // Don't trigger death during ending phase
            if (game != null && game.getState() != GameState.ENDING) {
                handleFakeDeath(player);
            }
        }
    }
    
    private void handleFakeDeath(Player player) {
        // Find the game
        Game game = plugin.getGameManager().getGames().values().stream()
            .filter(g -> g.getPlayers().contains(player))
            .findFirst()
            .orElse(null);
            
        if (game != null) {
            // Set spectator mode
            player.setGameMode(org.bukkit.GameMode.SPECTATOR);
            
            // Teleport to waiting area
            player.teleport(new org.bukkit.Location(game.getGameWorld(), 0.5, 151, 0.5));
            
            // Clear inventory and give spectator items
            player.getInventory().clear();
            
            // Give lobby bed
            ItemStack lobbyBed = new ItemStack(Material.RED_BED, 1);
            ItemMeta bedMeta = lobbyBed.getItemMeta();
            if (bedMeta != null) {
                bedMeta.setDisplayName(plugin.getConfigManager().getLobbyBedName());
                bedMeta.setLore(plugin.getConfigManager().getLobbyBedLore());
                lobbyBed.setItemMeta(bedMeta);
            }
            player.getInventory().setItem(8, lobbyBed); // Slot 9 (last slot)
            
            // Give compass for teleporting to players
            ItemStack compass = new ItemStack(Material.COMPASS, 1);
            ItemMeta compassMeta = compass.getItemMeta();
            if (compassMeta != null) {
                compassMeta.setDisplayName(plugin.getLanguageManager().getMessage("teleport-to-players"));
                compassMeta.setLore(java.util.Arrays.asList(plugin.getLanguageManager().getMessage("teleport-to-players-lore")));
                compass.setItemMeta(compassMeta);
            }
            player.getInventory().setItem(0, compass); // Slot 1 (first slot)
            
            // Handle player elimination in game
            plugin.getGameManager().playerDied(player);
        }
    }
}
