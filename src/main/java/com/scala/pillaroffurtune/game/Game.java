package com.scala.pillaroffurtune.game;

import com.scala.pillaroffurtune.PillarOfFortune;
import org.bukkit.*;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.FireworkEffect;
import org.bukkit.Color;

import java.util.*;

public class Game {
    
    private final PillarOfFortune plugin;
    private final String gameId;
    private final GameMode mode;
    private final World gameWorld;
    private final Set<Player> players;
    private final Set<Player> alivePlayers;
    private final Set<Player> spectators;
    private final Map<Player, Location> pillarLocations;
    private GameState state;
    private BukkitTask countdownTask;
    private BukkitTask itemGiveTask;
    private Location waitingArea;
 // Per evitare duplicati
    private BossBar itemTimerBar;
    
    public Game(PillarOfFortune plugin, String gameId, GameMode mode, World gameWorld) {
        this.plugin = plugin;
        this.gameId = gameId;
        this.mode = mode;
        this.countdownTask = null;
        this.itemGiveTask = null;
        this.waitingArea = null;
        this.gameWorld = gameWorld;
        this.players = new HashSet<>();
        this.alivePlayers = new HashSet<>();
        this.spectators = new HashSet<>();
        this.pillarLocations = new HashMap<>();
        this.state = GameState.WAITING;
        
        // Set waiting area location (center of the world at y=151, inside the glass cube)
        this.waitingArea = new Location(gameWorld, 0.5, 151, 0.5);
    }
    
    public void addPlayer(Player player) {
        players.add(player);
        alivePlayers.add(player);
        
        // Teleport to waiting area
        if (waitingArea != null) {
            plugin.getLogger().info("Teleporting player " + player.getName() + " to waiting area at " + waitingArea);
            player.teleport(waitingArea);
        } else {
            plugin.getLogger().warning("Waiting area is null for game " + gameId);
        }
        
        // Set gamemode and clear inventory and heal
        player.setGameMode(org.bukkit.GameMode.ADVENTURE);
        player.getInventory().clear();
        if (player.getHealth() < 20) {
            player.setHealth(20);
        }
        if (player.getFoodLevel() < 20) {
            player.setFoodLevel(20);
        }
        
        // Add bed to inventory to exit waiting area
        ItemStack lobbyBed = new ItemStack(Material.RED_BED, 1);
        ItemMeta bedMeta = lobbyBed.getItemMeta();
        if (bedMeta != null) {
            bedMeta.setDisplayName(plugin.getConfigManager().getLobbyBedName());
            bedMeta.setLore(plugin.getConfigManager().getLobbyBedLore());
            lobbyBed.setItemMeta(bedMeta);
        }
        player.getInventory().addItem(lobbyBed);
        
        // Check if we can start the game
        if (players.size() >= plugin.getConfigManager().getMinPlayers(mode.name().toLowerCase())) {
            startCountdown();
        }
    }
    
    public void removePlayer(Player player) {
        players.remove(player);
        alivePlayers.remove(player);
        spectators.remove(player);
        pillarLocations.remove(player);
        
        // IMPORTANT: Remove from GameManager tracking
        plugin.getGameManager().removePlayerFromGame(player);
        
        // Clear inventory completely (including bed)
        player.getInventory().clear();
        player.getInventory().setArmorContents(null);
        
        // Remove all potion effects
        player.getActivePotionEffects().forEach(effect -> 
            player.removePotionEffect(effect.getType()));
        
        // Reset health and hunger
        player.setHealth(player.getMaxHealth());
        player.setFoodLevel(20);
        player.setSaturation(20.0f);
        
        // Teleport back to lobby
        player.teleport(plugin.getConfigManager().getLobbyLocation());
        player.setGameMode(org.bukkit.GameMode.SURVIVAL);
        
        // Give lobby compass
        com.scala.pillaroffurtune.listeners.PlayerListener.giveLobbyCompass(player);
        
        // If we're in STARTING phase and don't have enough players, go back to WAITING
        if (state == GameState.STARTING) {
            int minPlayers = plugin.getConfigManager().getMinPlayers(mode.name().toLowerCase());
            if (players.size() < minPlayers) {
                state = GameState.WAITING;
                // The countdown task will handle the state change automatically
            }
        }
        
        checkGameEnd();
    }
    
    private void startCountdown() {
        if (state != GameState.WAITING) return;
        
        state = GameState.STARTING;
        
        countdownTask = new BukkitRunnable() {
            int countdown = 10; // Default countdown time
            
            @Override
            public void run() {
                // Check if we still have enough players
                int minPlayers = plugin.getConfigManager().getMinPlayers(mode.name().toLowerCase());
                if (players.size() < minPlayers) {
                    // Not enough players, cancel countdown and notify
                    for (Player player : players) {
                        player.sendTitle("§c§lWAITING", "§7Need " + (minPlayers - players.size()) + " more players", 0, 20, 10);
                    }
                    countdown = 10; // Reset countdown
                    return;
                }
                
                if (countdown <= 0) {
                    startGame();
                    cancel();
                    return;
                }
                
                // Broadcast countdown
                for (Player player : players) {
                    player.sendTitle("§e" + countdown, "§7Game starting...", 0, 20, 10);
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.0f);
                }
                
                countdown--;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }
    
    private void startGame() {
        state = GameState.ACTIVE;
        
        // Remove glass cube from waiting area
        plugin.getWorldManager().removeWaitingAreaGlass(gameWorld);
        
        // Teleport players to pillars with dynamic spacing based on actual player count
        List<Location> pillarLocs = plugin.getWorldManager().getPillarLocationsForPlayerCount(gameWorld, mode, alivePlayers.size());
        
        int pillarIndex = 0;
        for (Player player : new HashSet<>(alivePlayers)) {
            if (pillarIndex < pillarLocs.size()) {
                Location pillarLoc = pillarLocs.get(pillarIndex);
                pillarLocations.put(player, pillarLoc);
                player.teleport(pillarLoc);
                
                // Clear inventory and set survival mode
                player.getInventory().clear();
                player.setGameMode(org.bukkit.GameMode.SURVIVAL);
                
                pillarIndex++;
            }
        }
        
        // Create and show bossbar
        itemTimerBar = Bukkit.createBossBar(plugin.getConfigManager().getMessage("next-item-timer", String.valueOf(plugin.getConfigManager().getItemGiveInterval())), BarColor.GREEN, BarStyle.SOLID);
        for (Player player : alivePlayers) {
            itemTimerBar.addPlayer(player);
        }
        itemTimerBar.setVisible(true);
        
        // Start item giving task
        startItemGiveTask();
    }
    
    private void startItemGiveTask() {
        int interval = plugin.getConfigManager().getItemGiveInterval();
        
        itemGiveTask = new BukkitRunnable() {
            int countdown = interval;
            
            public void run() {
                if (state != GameState.ACTIVE) {
                    if (itemTimerBar != null) {
                        itemTimerBar.removeAll();
                        itemTimerBar.setVisible(false);
                    }
                    cancel();
                    return;
                }
                
                if (countdown <= 0) {
                    // Give items and reset countdown
                    giveRandomItems();
                    countdown = interval;
                    
                    // Update bossbar
                    if (itemTimerBar != null) {
                        String timerMessage = plugin.getConfigManager().getMessage("next-item-timer", String.valueOf(countdown));
                        if (plugin.getConfigManager().isDebugEnabled()) {
                            plugin.getLogger().info("DEBUG: Boss bar timer message: " + timerMessage);
                        }
                        itemTimerBar.setTitle(timerMessage);
                        itemTimerBar.setProgress(1.0);
                    }
                } else {
                    // Update bossbar countdown
                    if (itemTimerBar != null) {
                        String timerMessage = plugin.getConfigManager().getMessage("next-item-timer", String.valueOf(countdown));
                        if (plugin.getConfigManager().isDebugEnabled()) {
                            plugin.getLogger().info("DEBUG: Boss bar countdown message: " + timerMessage);
                        }
                        itemTimerBar.setTitle(timerMessage);
                        itemTimerBar.setProgress((double) countdown / interval);
                        
                        // Change color based on time remaining
                        if (countdown <= 5) {
                            itemTimerBar.setColor(BarColor.RED);
                        } else if (countdown <= 10) {
                            itemTimerBar.setColor(BarColor.YELLOW);
                        } else {
                            itemTimerBar.setColor(BarColor.GREEN);
                        }
                    }
                    countdown--;
                }
            }
        }.runTaskTimer(plugin, 20L, 20L); // Run every second
    }
    
    private void giveRandomItems() {
        Random random = new Random();
        
        // Get blocks list from config
        List<String> configItems = plugin.getConfigManager().getRandomItems();
        List<Material> availableBlocks = new ArrayList<>();
        
        // Convert string items to Materials (not just blocks)
        for (String itemString : configItems) {
            try {
                Material material = Material.valueOf(itemString.toUpperCase());
                availableBlocks.add(material);
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Invalid material in config: " + itemString);
            }
        }
        
        // If no valid blocks found, use fallback
        if (availableBlocks.isEmpty()) {
            availableBlocks = Arrays.asList(
                Material.STONE, Material.COBBLESTONE, Material.DIRT, Material.GRASS_BLOCK,
                Material.SAND, Material.GRAVEL, Material.OAK_LOG, Material.OAK_PLANKS
            );
        }
        
        // Separate blocks and items for alternating system
        List<Material> blocks = new ArrayList<>();
        List<Material> items = new ArrayList<>();
        
        for (Material material : availableBlocks) {
            if (material.isBlock()) {
                blocks.add(material);
            } else {
                items.add(material);
            }
        }
        
        // Add some default items if none found
        if (items.isEmpty()) {
            items = Arrays.asList(
                Material.IRON_SWORD, Material.BOW, Material.ARROW, Material.COOKED_BEEF,
                Material.GOLDEN_APPLE, Material.ENDER_PEARL, Material.FISHING_ROD, Material.FLINT_AND_STEEL
            );
        }
        
        // Create priority lists for combat items
        List<Material> combatItems = Arrays.asList(
            Material.IRON_SWORD, Material.DIAMOND_SWORD, Material.STONE_SWORD,
            Material.IRON_HELMET, Material.IRON_CHESTPLATE, Material.IRON_LEGGINGS, Material.IRON_BOOTS,
            Material.LEATHER_HELMET, Material.LEATHER_CHESTPLATE, Material.LEATHER_LEGGINGS, Material.LEATHER_BOOTS,
            Material.CHAINMAIL_HELMET, Material.CHAINMAIL_CHESTPLATE, Material.CHAINMAIL_LEGGINGS, Material.CHAINMAIL_BOOTS,
            Material.BOW, Material.CROSSBOW, Material.SHIELD
        );
        
        // Give items with priority to combat gear
        for (Player player : new HashSet<>(alivePlayers)) {
            Material randomItem;
            
            // 40% chance for combat items, 60% chance for regular items
            if (random.nextInt(100) < 40 && !combatItems.isEmpty()) {
                // Give priority combat item
                randomItem = combatItems.get(random.nextInt(combatItems.size()));
            } else {
                // Give regular random item from all available
                randomItem = availableBlocks.get(random.nextInt(availableBlocks.size()));
            }
            
            ItemStack item = new ItemStack(randomItem, 1);
            player.getInventory().addItem(item);
            
            if (plugin.getConfigManager().isDebugEnabled()) {
                boolean isCombat = combatItems.contains(randomItem);
                plugin.getLogger().info("DEBUG: Player " + player.getName() + " received " + 
                    (isCombat ? "COMBAT" : "regular") + " item: " + randomItem.name());
            }
            
            player.sendMessage(plugin.getConfigManager().getPrefix() + 
                plugin.getConfigManager().getMessage("item-received", randomItem.name().toLowerCase().replace("_", " ")));
        }
    }
    
    public void eliminatePlayer(Player player) {
        if (!alivePlayers.contains(player)) return;
        
        alivePlayers.remove(player);
        spectators.add(player);
        
        // Add loss to player data
        plugin.getGameManager().getPlayerData(player).addLoss();
        
        // Instead of spectator mode, give speed, invisibility and flight in adventure mode
        player.setGameMode(org.bukkit.GameMode.ADVENTURE);
        player.setAllowFlight(true);
        player.setFlying(true);
        player.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.SPEED, Integer.MAX_VALUE, 1, false, false));
        player.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.INVISIBILITY, Integer.MAX_VALUE, 0, false, false));
        
        // Broadcast elimination
        String eliminationMessage = plugin.getConfigManager().getMessage("player-eliminated", 
            player.getName(), String.valueOf(alivePlayers.size()));
        
        for (Player p : players) {
            p.sendMessage(plugin.getConfigManager().getPrefix() + eliminationMessage);
        }
        
        checkGameEnd();
    }
    
    private void checkGameEnd() {
        if (alivePlayers.size() <= 1 && state == GameState.ACTIVE) {
            endGame();
        }
    }
    
    private void endGame() {
        state = GameState.ENDING;
        
        // Cancel tasks
        if (itemGiveTask != null) {
            itemGiveTask.cancel();
        }
        
        // Determine winner
        Player winner = alivePlayers.isEmpty() ? null : alivePlayers.iterator().next();
        
        if (winner != null) {
            // Update winner data
            plugin.getGameManager().getPlayerData(winner).addWin();
            
            // Add losses to all other players who didn't win
            for (Player player : players) {
                if (!player.equals(winner) && !spectators.contains(player)) {
                    plugin.getGameManager().getPlayerData(player).addLoss();
                }
            }
            
            // Set winner to spectator immediately
            winner.setGameMode(org.bukkit.GameMode.SPECTATOR);
            
            // Show winner message and fireworks
            showWinner(winner);
        } else {
            // No winner (all eliminated), add losses to all players who haven't already got one
            for (Player player : players) {
                if (!spectators.contains(player)) {
                    plugin.getGameManager().getPlayerData(player).addLoss();
                }
            }
        }
        
        // Winner resta 10 secondi nella mappa, poi va alla lobby
        new BukkitRunnable() {
            @Override
            public void run() {
                // Remove and hide bossbar for all players
                if (itemTimerBar != null) {
                    itemTimerBar.removeAll();
                    itemTimerBar.setVisible(false);
                    itemTimerBar = null;
                }
                
                // Teleport all players back to lobby immediately with correct gamemode
                for (Player player : new HashSet<>(players)) {
                    // Clear inventory completely
                    player.getInventory().clear();
                    player.getInventory().setArmorContents(null);
                    // Remove all potion effects
                    player.getActivePotionEffects().forEach(effect -> 
                        player.removePotionEffect(effect.getType()));
                    // Disable flight and set survival mode immediately
                    player.setAllowFlight(false);
                    player.setFlying(false);
                    player.setGameMode(org.bukkit.GameMode.SURVIVAL);
                    // Give lobby compass
                    com.scala.pillaroffurtune.listeners.PlayerListener.giveLobbyCompass(player);
                }
                
                // Save all player data to database
                for (Player player : players) {
                    plugin.getDatabaseManager().savePlayerData(
                        plugin.getGameManager().getPlayerData(player)
                    );
                }
                
                // Teleport all players to lobby
                for (Player player : new HashSet<>(players)) {
                    removePlayer(player);
                }
                
                // Clear all collections
                players.clear();
                alivePlayers.clear();
                spectators.clear();
                pillarLocations.clear();
                
                // Clean up the game after a short delay
                new BukkitRunnable() {
                    @Override
                    public void run() {
                        // Delete game world
                        plugin.getWorldManager().deleteGameWorld(gameWorld);
                        
                        // Clean up the game
                        plugin.getGameManager().removeGame(gameId);
                    }
                }.runTaskLater(plugin, 20L); // 1 second delay
            }
        }.runTaskLater(plugin, 200L); // 10 seconds delay for winner
    }
    
    private void showWinner(Player winner) {
        String winnerMessage = plugin.getConfigManager().getMessage("winner", winner.getName());
        
        for (Player player : players) {
            player.sendMessage(plugin.getConfigManager().getPrefix() + winnerMessage);
            player.sendTitle(plugin.getConfigManager().getMessage("winner-title"), 
                plugin.getConfigManager().getMessage("winner-subtitle", winner.getName()), 20, 60, 20);
            player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
            
            // Spawn fireworks at winner's location
            if (winner != null) {
                spawnFireworks(winner.getLocation());
            }
        }
    }
    
    private void spawnFireworks(Location location) {
        new BukkitRunnable() {
            int count = 0;
            
            @Override
            public void run() {
                if (count >= 5) {
                    cancel();
                    return;
                }
                
                Firework firework = location.getWorld().spawn(location.add(0, 10, 0), Firework.class);
                FireworkMeta meta = firework.getFireworkMeta();
                
                meta.addEffect(FireworkEffect.builder()
                    .with(FireworkEffect.Type.BALL_LARGE)
                    .withColor(Color.ORANGE, Color.YELLOW)
                    .withFade(Color.RED)
                    .trail(true)
                    .build());
                
                meta.setPower(1);
                firework.setFireworkMeta(meta);
                
                count++;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }
    
    // Metodi per GameManager
    public boolean isFull() {
        return players.size() >= plugin.getConfigManager().getMaxPlayers(mode.name().toLowerCase());
    }
    
    public void playerDied(Player player) {
        eliminatePlayer(player);
    }
    
    // Getters
    public String getGameId() { return gameId; }
    public GameMode getMode() { return mode; }
    public World getGameWorld() { return gameWorld; }
    public Set<Player> getPlayers() { return new HashSet<>(players); }
    public Set<Player> getAlivePlayers() { return new HashSet<>(alivePlayers); }
    public Set<Player> getSpectators() { return new HashSet<>(spectators); }
    public GameState getState() { return state; }
}
