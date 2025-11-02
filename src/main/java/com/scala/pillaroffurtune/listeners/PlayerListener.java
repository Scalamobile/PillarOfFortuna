package com.scala.pillaroffurtune.listeners;

import com.scala.pillaroffurtune.PillarOfFortune;
import com.scala.pillaroffurtune.data.PlayerData;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class PlayerListener implements Listener {
    
    private final PillarOfFortune plugin;
    
    public PlayerListener(PillarOfFortune plugin) {
        this.plugin = plugin;
    }
    
    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        
        // Load player data from database asynchronously
        plugin.getDatabaseManager().loadPlayerData(player.getUniqueId()).thenAccept(playerData -> {
            if (playerData == null) {
                // Create new player data if not exists
                playerData = new PlayerData(player.getUniqueId());
                plugin.getDatabaseManager().savePlayerData(playerData);
            }
            
            // Cache the player data in GameManager
            plugin.getGameManager().cachePlayerData(player, playerData);
            
            // Create scoreboard after data is loaded (run on main thread)
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                plugin.getScoreboardManager().createScoreboard(player);
            });
        });
        
        // Clean up any residual game state (safety check)
        if (plugin.getGameManager().isInGame(player)) {
            plugin.getGameManager().leaveGame(player);
        }
        
        // Teleport to lobby
        Location lobbyLocation = plugin.getConfigManager().getLobbyLocation();
        if (lobbyLocation != null) {
            player.teleport(lobbyLocation);
        }
        
        // Give lobby compass
        giveLobbyCompass(player);
    }
    
    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        
        // Remove from game if in one
        if (plugin.getGameManager().isInGame(player)) {
            plugin.getGameManager().leaveGame(player);
        }
        
        // Remove from party if in one
        if (plugin.getPartyManager().hasParty(player)) {
            plugin.getPartyManager().leaveParty(player);
        }
        plugin.getScoreboardManager().removeScoreboard(player);
    }
    
    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        
        // Handle death in game
        if (plugin.getGameManager().isInGame(player)) {
            plugin.getGameManager().playerDied(player);
            
            // Clear drops in game
            event.getDrops().clear();
            event.setDroppedExp(0);
        }
    }
    
    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        
        if (item == null || !item.hasItemMeta() || !item.getItemMeta().hasDisplayName()) {
            return;
        }
        
        // Handle lobby bed click
        if (item.getType() == Material.RED_BED && 
            item.getItemMeta().getDisplayName().equals(plugin.getConfigManager().getLobbyBedName())) {
            
            event.setCancelled(true);
            
            // Teleport to lobby and leave game
            if (plugin.getGameManager().isInGame(player)) {
                plugin.getGameManager().leaveGame(player);
            } else {
                player.teleport(plugin.getConfigManager().getLobbyLocation());
            }
        }
    }
    
    private void giveLobbyItems(Player player) {
        // Clear inventory first
        player.getInventory().clear();
        
        // Give compass for game modes
        ItemStack compass = new ItemStack(Material.COMPASS, 1);
        ItemMeta compassMeta = compass.getItemMeta();
        if (compassMeta != null) {
            compassMeta.setDisplayName("§aModalità di Gioco");
            compassMeta.setLore(java.util.Arrays.asList("§7Click per selezionare una modalità di gioco"));
            compass.setItemMeta(compassMeta);
        }
        player.getInventory().setItem(4, compass); // Slot centrale (5)
    }
    
    // Metodo pubblico per dare la bussola da altri listener
    public static void giveLobbyCompass(Player player) {
        // Clear inventory first
        player.getInventory().clear();
        
        // Get plugin instance for language manager
        PillarOfFortune plugin = PillarOfFortune.getInstance();
        
        // Give compass for game modes
        ItemStack compass = new ItemStack(Material.COMPASS, 1);
        ItemMeta compassMeta = compass.getItemMeta();
        if (compassMeta != null) {
            compassMeta.setDisplayName(plugin.getLanguageManager().getMessage("game-mode-compass"));
            compassMeta.setLore(java.util.Arrays.asList(plugin.getLanguageManager().getMessage("game-mode-compass-lore")));
            compass.setItemMeta(compassMeta);
        }
        player.getInventory().setItem(4, compass); // Slot centrale (5)
    }
}
