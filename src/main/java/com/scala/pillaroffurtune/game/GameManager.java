package com.scala.pillaroffurtune.game;

import com.scala.pillaroffurtune.PillarOfFortune;
import com.scala.pillaroffurtune.data.PlayerData;
import com.scala.pillaroffurtune.party.Party;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
public class GameManager {
    
    private final PillarOfFortune plugin;
    private final Map<String, Game> games;
    private final Map<Player, Game> playerGames;
    private Map<Player, PlayerData> playerData = new HashMap<>();
    private Map<Player, Long> joinCooldowns = new HashMap<>();
    private Set<Player> buildModePlayers = new HashSet<>();
    
    public GameManager(PillarOfFortune plugin) {
        this.plugin = plugin;
        this.games = new HashMap<>();
        this.playerGames = new HashMap<>();
        this.playerData = new HashMap<>();
        this.joinCooldowns = new HashMap<>();
    }
    
    public void joinGame(Player player, GameMode mode) {
        // Check if player is already in a game
        if (isInGame(player)) {
            player.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("already-in-game"));
            return;
        }
        
        // Check cooldown to prevent double-clicking
        long currentTime = System.currentTimeMillis();
        Long lastJoinTime = joinCooldowns.get(player);
        
        if (lastJoinTime != null && (currentTime - lastJoinTime) < 1000) { // 1 second cooldown
            player.sendMessage(plugin.getConfigManager().getPrefix() + 
                plugin.getLanguageManager().getMessage("already-joining"));
            return;
        }
        
        // Set cooldown - no need for map configuration message with preloaded worlds
        joinCooldowns.put(player, currentTime);
        
        // Handle party logic
        Party party = plugin.getPartyManager().getParty(player);
        if (party != null) {
            if (party.isLeader(player)) {
                // Leader joins, bring all party members
                for (Player member : party.getMembers()) {
                    if (!isInGame(member)) {
                        joinGameInternal(member, mode);
                    }
                }
            } else {
                player.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("party-leader-only"));
                return;
            }
        } else {
            joinGameInternal(player, mode);
        }
    }
    
    private void joinGameInternal(Player player, GameMode mode) {
        // Find available game or create new one
        Game game = findAvailableGame(mode);
        if (game == null) {
            game = createNewGame(mode);
        }
        
        if (game == null) {
            player.sendMessage(plugin.getConfigManager().getPrefix() + "§cFailed to create game world! Please try again.");
            joinCooldowns.remove(player); // Remove cooldown on failure
            return;
        }
        
        // Add player to game
        game.addPlayer(player);
        playerGames.put(player, game);
        
        String modeName = mode.name().toLowerCase();
        int currentPlayers = game.getPlayers().size();
        int maxPlayers = plugin.getConfigManager().getMaxPlayers(modeName);
        
        String message = plugin.getLanguageManager().getMessage("joined-game", 
            modeName, String.valueOf(currentPlayers), String.valueOf(maxPlayers));
        
        player.sendMessage(plugin.getConfigManager().getPrefix() + message);
    }
    
    private Game findAvailableGame(GameMode mode) {
        for (Game game : games.values()) {
            if (game.getMode() == mode && 
                game.getState() == GameState.WAITING && 
                !game.isFull()) {
                return game;
            }
        }
        return null;
    }
    
    private Game createNewGame(GameMode mode) {
        String gameId = UUID.randomUUID().toString();
        
        // Get preloaded world (much faster than creating new one)
        org.bukkit.World gameWorld = plugin.getWorldManager().getPreloadedWorld(mode);
        
        if (gameWorld == null) {
            plugin.getLogger().severe("Failed to get preloaded world for mode: " + mode);
            return null;
        }
        
        Game game = new Game(plugin, gameId, mode, gameWorld);
        games.put(gameId, game);
        
        plugin.getLogger().info("Created new game: " + gameId + " for mode: " + mode + " using preloaded world");
        return game;
    }
    
    public void leaveGame(Player player) {
        Game game = playerGames.get(player);
        if (game != null) {
            game.removePlayer(player);
            playerGames.remove(player);
        }
    }
    
    public void removePlayerFromGame(Player player) {
        playerGames.remove(player);
        // Also remove from build mode if they were in it
        buildModePlayers.remove(player);
        if (plugin.getConfigManager().isDebugEnabled()) {
            plugin.getLogger().info("DEBUG: Removed player " + player.getName() + " from game tracking");
        }
    }
    
    public void playerDied(Player player) {
        Game game = playerGames.get(player);
        if (game != null) {
            game.playerDied(player);
        }
    }
    
    public boolean isInGame(Player player) {
        return playerGames.containsKey(player);
    }
    
    public GameMode getPlayerGameMode(Player player) {
        Game game = playerGames.get(player);
        return game != null ? game.getMode() : null;
    }
    
    public PlayerData getPlayerData(Player player) {
        return playerData.get(player);
    }
    
    public void removePlayerCooldown(Player player) {
        joinCooldowns.remove(player);
    }
    
    public void cachePlayerData(Player player, PlayerData data) {
        playerData.put(player, data);
    }
    
    public boolean isBuildMode(Player player) {
        return buildModePlayers.contains(player);
    }
    
    public void setBuildMode(Player player, boolean buildMode) {
        if (buildMode) {
            buildModePlayers.add(player);
        } else {
            buildModePlayers.remove(player);
        }
    }
    
    public void removeGame(String gameId) {
        Game game = games.remove(gameId);
        if (game != null) {
            // Remove all players from the game mapping
            for (Player player : game.getPlayers()) {
                playerGames.remove(player);
            }
            
            // Clean up the world
            plugin.getWorldManager().deleteGameWorld(game.getGameWorld());
        }
    }
    
    public void shutdown() {
        // End all active games
        for (Game game : games.values()) {
            for (Player player : game.getPlayers()) {
                game.removePlayer(player);
            }
        }
        games.clear();
        playerGames.clear();
    }
    
    public Map<String, Game> getGames() {
        return games;
    }
}
