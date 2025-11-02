package com.scala.pillaroffurtune.listeners;

import com.scala.pillaroffurtune.PillarOfFortune;
import com.scala.pillaroffurtune.game.Game;
import com.scala.pillaroffurtune.game.GameState;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

public class PvPListener implements Listener {
    
    private final PillarOfFortune plugin;
    
    public PvPListener(PillarOfFortune plugin) {
        this.plugin = plugin;
    }
    
    @EventHandler
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        // Check if both entities are players
        if (!(event.getEntity() instanceof Player) || !(event.getDamager() instanceof Player)) {
            return;
        }
        
        Player victim = (Player) event.getEntity();
        Player attacker = (Player) event.getDamager();
        
        // Disable PvP in lobby (when players are not in game)
        if (!plugin.getGameManager().isInGame(victim) || !plugin.getGameManager().isInGame(attacker)) {
            event.setCancelled(true);
            attacker.sendMessage(plugin.getConfigManager().getPrefix() + "§cPvP is disabled in lobby!");
            return;
        }
        
        // Get the game
        Game game = plugin.getGameManager().getGames().values().stream()
            .filter(g -> g.getPlayers().contains(victim) && g.getPlayers().contains(attacker))
            .findFirst()
            .orElse(null);
            
        if (game != null) {
            // Disable PvP during WAITING and STARTING phases
            if (game.getState() == GameState.WAITING || game.getState() == GameState.STARTING) {
                event.setCancelled(true);
                attacker.sendMessage(plugin.getConfigManager().getPrefix() + "§cPvP is disabled during the waiting phase!");
                return;
            }
            
            // Prevent dead players (spectators) from attacking or being attacked
            if (game.getSpectators().contains(attacker)) {
                event.setCancelled(true);
                if (plugin.getConfigManager().isDebugEnabled()) {
                    plugin.getLogger().info("DEBUG: Preventing dead player " + attacker.getName() + " from attacking");
                }
                return;
            }
            
            if (game.getSpectators().contains(victim)) {
                event.setCancelled(true);
                if (plugin.getConfigManager().isDebugEnabled()) {
                    plugin.getLogger().info("DEBUG: Preventing attack on dead player " + victim.getName());
                }
                return;
            }
        }
    }
}
