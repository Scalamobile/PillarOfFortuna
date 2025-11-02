package com.scala.pillaroffurtune.listeners;

import com.scala.pillaroffurtune.PillarOfFortune;
import com.scala.pillaroffurtune.game.Game;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.Material;
import org.bukkit.Bukkit;

import java.util.List;
import java.util.ArrayList;

public class SpectatorListener implements Listener {
    
    private final PillarOfFortune plugin;
    
    public SpectatorListener(PillarOfFortune plugin) {
        this.plugin = plugin;
    }
    
    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        
        // Check if player is in a game and is spectator
        if (!plugin.getGameManager().isInGame(player)) {
            return;
        }
        
        if (item == null || item.getType() != Material.COMPASS) {
            return;
        }
        
        // Check if it's the teleport compass
        if (item.hasItemMeta() && item.getItemMeta().hasDisplayName() && 
            item.getItemMeta().getDisplayName().contains(plugin.getLanguageManager().getMessage("teleport-to-players"))) {
            
            if (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK) {
                event.setCancelled(true);
                openTeleportGUI(player);
            }
        }
        
        // Check if it's the lobby bed
        if (item.getType() == Material.RED_BED) {
            if (item.hasItemMeta() && item.getItemMeta().hasDisplayName() && 
                item.getItemMeta().getDisplayName().contains(plugin.getLanguageManager().getMessage("return-to-lobby"))) {
                
                if (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK) {
                    event.setCancelled(true);
                    plugin.getGameManager().leaveGame(player);
                }
            }
        }
    }
    
    private void openTeleportGUI(Player spectator) {
        // Find the game
        Game game = plugin.getGameManager().getGames().values().stream()
            .filter(g -> g.getSpectators().contains(spectator))
            .findFirst()
            .orElse(null);
            
        if (game == null) {
            return;
        }
        
        // Get alive players
        List<Player> alivePlayers = new ArrayList<>(game.getAlivePlayers());
        
        if (alivePlayers.isEmpty()) {
            spectator.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("no-alive-players"));
            return;
        }
        
        // Create GUI
        int size = Math.min(54, ((alivePlayers.size() + 8) / 9) * 9); // Round up to nearest 9
        Inventory gui = Bukkit.createInventory(null, size, plugin.getLanguageManager().getMessage("teleport-to-players"));
        
        // Add player heads
        for (int i = 0; i < alivePlayers.size(); i++) {
            Player alivePlayer = alivePlayers.get(i);
            ItemStack head = new ItemStack(Material.PLAYER_HEAD, 1);
            SkullMeta skullMeta = (SkullMeta) head.getItemMeta();
            if (skullMeta != null) {
                skullMeta.setOwningPlayer(alivePlayer);
                skullMeta.setDisplayName("§a" + alivePlayer.getName());
                skullMeta.setLore(java.util.Arrays.asList(plugin.getLanguageManager().getMessage("teleport-to-players-lore")));
                head.setItemMeta(skullMeta);
            }
            gui.setItem(i, head);
        }
        
        spectator.openInventory(gui);
    }
    
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        
        Player player = (Player) event.getWhoClicked();
        
        // Check if it's the teleport GUI
        if (event.getView().getTitle().equals(plugin.getLanguageManager().getMessage("teleport-to-players"))) {
            event.setCancelled(true);
            
            ItemStack clickedItem = event.getCurrentItem();
            if (clickedItem != null && clickedItem.getType() == Material.PLAYER_HEAD) {
                SkullMeta skullMeta = (SkullMeta) clickedItem.getItemMeta();
                if (skullMeta != null && skullMeta.getOwningPlayer() != null) {
                    Player targetPlayer = skullMeta.getOwningPlayer().getPlayer();
                    if (targetPlayer != null && targetPlayer.isOnline()) {
                        player.teleport(targetPlayer.getLocation().add(0, 2, 0));
                        player.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getConfigManager().getMessage("teleported-to-player", targetPlayer.getName()));
                        player.closeInventory();
                    } else {
                        player.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getConfigManager().getMessage("player-not-online"));
                    }
                }
            }
        }
    }
}
