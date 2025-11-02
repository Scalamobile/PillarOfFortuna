package com.scala.pillaroffurtune.listeners;

import com.scala.pillaroffurtune.PillarOfFortune;
import com.scala.pillaroffurtune.game.Game;
import com.scala.pillaroffurtune.game.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.Material;
import org.bukkit.Bukkit;

public class LobbyListener implements Listener {
    
    private final PillarOfFortune plugin;
    
    public LobbyListener(PillarOfFortune plugin) {
        this.plugin = plugin;
    }
    
    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        
        // Check if player is NOT in a game (in lobby)
        if (plugin.getGameManager().isInGame(player)) {
            return;
        }
        
        if (item == null || item.getType() != Material.COMPASS) {
            return;
        }
        
        // Check if it's the game mode compass
        String compassName = plugin.getLanguageManager().getMessage("game-mode-compass");
        if (item.hasItemMeta() && item.getItemMeta().hasDisplayName() && 
            item.getItemMeta().getDisplayName().contains(compassName.replaceAll("§[0-9a-fk-or]", ""))) {
            
            if (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK) {
                event.setCancelled(true);
                openGameModeGUI(player);
            }
        }
    }
    
    private void openGameModeGUI(Player player) {
        // Create GUI for game modes
        String guiTitle = plugin.getLanguageManager().getMessage("game-mode-gui-title");
        Inventory gui = Bukkit.createInventory(null, 27, guiTitle);
        
        // Solo mode
        ItemStack soloItem = new ItemStack(Material.IRON_SWORD, 1);
        ItemMeta soloMeta = soloItem.getItemMeta();
        if (soloMeta != null) {
            soloMeta.setDisplayName(plugin.getLanguageManager().getMessage("gui-solo-name"));
            soloMeta.setLore(java.util.Arrays.asList(plugin.getLanguageManager().getMessage("gui-solo-lore")));
            soloItem.setItemMeta(soloMeta);
        }
        gui.setItem(10, soloItem);
        
        // Duo mode
        ItemStack duoItem = new ItemStack(Material.GOLDEN_SWORD, 1);
        ItemMeta duoMeta = duoItem.getItemMeta();
        if (duoMeta != null) {
            duoMeta.setDisplayName(plugin.getLanguageManager().getMessage("gui-duo-name"));
            duoMeta.setLore(java.util.Arrays.asList(plugin.getLanguageManager().getMessage("gui-duo-lore")));
            duoItem.setItemMeta(duoMeta);
        }
        gui.setItem(12, duoItem);
        
        // Trio mode
        ItemStack trioItem = new ItemStack(Material.NETHERITE_SWORD, 1);
        ItemMeta trioMeta = trioItem.getItemMeta();
        if (trioMeta != null) {
            trioMeta.setDisplayName(plugin.getLanguageManager().getMessage("gui-trio-name"));
            trioMeta.setLore(java.util.Arrays.asList(plugin.getLanguageManager().getMessage("gui-trio-lore")));
            trioItem.setItemMeta(trioMeta);
        }
        gui.setItem(14, trioItem);
        
        // Squad mode
        ItemStack squadItem = new ItemStack(Material.DIAMOND_SWORD, 1);
        ItemMeta squadMeta = squadItem.getItemMeta();
        if (squadMeta != null) {
            squadMeta.setDisplayName(plugin.getLanguageManager().getMessage("gui-squad-name"));
            squadMeta.setLore(java.util.Arrays.asList(plugin.getLanguageManager().getMessage("gui-squad-lore")));
            squadItem.setItemMeta(squadMeta);
        }
        gui.setItem(16, squadItem);
        
        player.openInventory(gui);
    }
    
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        
        Player player = (Player) event.getWhoClicked();
        
        // Check if it's the game mode GUI
        String guiTitle = plugin.getLanguageManager().getMessage("game-mode-gui-title");
        if (event.getView().getTitle().equals(guiTitle)) {
            event.setCancelled(true);
            
            ItemStack clickedItem = event.getCurrentItem();
            if (clickedItem != null && clickedItem.hasItemMeta()) {
                String displayName = clickedItem.getItemMeta().getDisplayName();
                
                GameMode selectedMode = null;
                if (displayName.contains("Solo")) {
                    selectedMode = GameMode.SOLO;
                } else if (displayName.contains("Duo")) {
                    selectedMode = GameMode.DUO;
                } else if (displayName.contains("Trio")) {
                    selectedMode = GameMode.TRIO;
                } else if (displayName.contains("Squad")) {
                    selectedMode = GameMode.SQUAD;
                }
                
                if (selectedMode != null) {
                    player.closeInventory();
                    plugin.getGameManager().joinGame(player, selectedMode);
                    String message = plugin.getConfigManager().getMessage("mode-selected", selectedMode.name().toLowerCase());
                    player.sendMessage(plugin.getConfigManager().getPrefix() + message);
                }
            }
        }
    }
    
    @EventHandler
    public void onEntityDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        
        Player player = (Player) event.getEntity();
        boolean inGame = plugin.getGameManager().isInGame(player);
        
        if (plugin.getConfigManager().isDebugEnabled()) {
            plugin.getLogger().info("DEBUG: EntityDamage - Player: " + player.getName() + ", InGame: " + inGame + ", Cause: " + event.getCause());
        }
        
        // Disable fall damage in lobby
        if (!inGame && event.getCause() == EntityDamageEvent.DamageCause.FALL) {
            if (plugin.getConfigManager().isDebugEnabled()) {
                plugin.getLogger().info("DEBUG: Cancelling fall damage for " + player.getName());
            }
            event.setCancelled(true);
        }
        
        // Protect dead players (spectators) from all damage
        if (inGame) {
            // Find the game this player is in
            Game game = plugin.getGameManager().getGames().values().stream()
                .filter(g -> g.getPlayers().contains(player))
                .findFirst()
                .orElse(null);
                
            if (game != null && game.getSpectators().contains(player)) {
                if (plugin.getConfigManager().isDebugEnabled()) {
                    plugin.getLogger().info("DEBUG: Cancelling damage for dead player " + player.getName());
                }
                event.setCancelled(true);
            }
        }
    }
    
    @EventHandler
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        boolean inGame = plugin.getGameManager().isInGame(player);
        
        if (plugin.getConfigManager().isDebugEnabled()) {
            plugin.getLogger().info("DEBUG: PlayerDropItem - Player: " + player.getName() + ", InGame: " + inGame);
        }
        
        // Disable item dropping in lobby
        if (!inGame) {
            if (plugin.getConfigManager().isDebugEnabled()) {
                plugin.getLogger().info("DEBUG: Cancelling item drop for " + player.getName());
            }
            event.setCancelled(true);
        }
    }
    
    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        boolean inGame = plugin.getGameManager().isInGame(player);
        
        if (plugin.getConfigManager().isDebugEnabled()) {
            plugin.getLogger().info("DEBUG: BlockBreak - Player: " + player.getName() + ", InGame: " + inGame);
        }
        
        // Disable block breaking in lobby (unless in build mode)
        if (!inGame && !plugin.getGameManager().isBuildMode(player)) {
            if (plugin.getConfigManager().isDebugEnabled()) {
                plugin.getLogger().info("DEBUG: Cancelling block break for " + player.getName());
            }
            event.setCancelled(true);
        }
    }
    
    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        boolean inGame = plugin.getGameManager().isInGame(player);
        
        if (plugin.getConfigManager().isDebugEnabled()) {
            plugin.getLogger().info("DEBUG: BlockPlace - Player: " + player.getName() + ", InGame: " + inGame);
        }
        
        // Disable block placing in lobby (unless in build mode)
        if (!inGame && !plugin.getGameManager().isBuildMode(player)) {
            if (plugin.getConfigManager().isDebugEnabled()) {
                plugin.getLogger().info("DEBUG: Cancelling block place for " + player.getName());
            }
            event.setCancelled(true);
        }
    }
}
