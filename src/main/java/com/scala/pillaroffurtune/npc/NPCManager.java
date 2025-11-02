package com.scala.pillaroffurtune.npc;

import com.scala.pillaroffurtune.PillarOfFortune;
import com.scala.pillaroffurtune.game.GameMode;
import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class NPCManager implements Listener {
    
    private final PillarOfFortune plugin;
    private final Map<UUID, String> npcModes; // ArmorStand UUID -> mode
    private File npcConfigFile;
    private FileConfiguration npcConfig;
    
    public NPCManager(PillarOfFortune plugin) {
        this.plugin = plugin;
        this.npcModes = new HashMap<>();
        
        // Initialize NPC config file
        this.npcConfigFile = new File(plugin.getDataFolder(), "npcs.yml");
        this.npcConfig = YamlConfiguration.loadConfiguration(npcConfigFile);
        
        // Register listener
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        
        // Load existing NPCs from config
        loadNPCsFromConfig();
    }
    
    public void createNPC(Location location, String mode, Player creator) {
        try {
            String npcName = getDisplayName(mode);
            
            // Use FancyNpcs command to create NPC at specific location
            String createCommand = "npc create " + npcName + 
                " --location " + location.getBlockX() + " " + location.getBlockY() + " " + location.getBlockZ() + 
                " --world " + location.getWorld().getName();
            
            plugin.getServer().dispatchCommand(plugin.getServer().getConsoleSender(), createCommand);
            
            // Wait a bit for NPC creation then set up the click action
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                // Add click action to the NPC using FancyNpcs syntax
                plugin.getServer().dispatchCommand(plugin.getServer().getConsoleSender(), 
                    "npc action " + npcName + " any_click add player_command pof join " + mode.toLowerCase());
                
                if (plugin.getConfigManager().isDebugEnabled()) {
                    plugin.getLogger().info("DEBUG: Created FancyNpcs NPC: " + npcName + " for mode: " + mode);
                }
                
                // Send success message to creator
                creator.sendMessage(plugin.getConfigManager().getPrefix() + 
                    plugin.getLanguageManager().getMessage("npc-created", mode.toLowerCase()));
                
            }, 40L); // 2 second delay to ensure NPC is created
            
            plugin.getLogger().info("Creating FancyNpcs NPC for " + mode + " mode at " + 
                location.getWorld().getName() + " " + location.getBlockX() + "," + 
                location.getBlockY() + "," + location.getBlockZ());
            
        } catch (Exception e) {
            plugin.getLogger().severe("Error creating NPC: " + e.getMessage());
            e.printStackTrace();
            creator.sendMessage(plugin.getConfigManager().getPrefix() + "§cError creating NPC: " + e.getMessage());
        }
    }
    
    public void removeNPC(String npcName, Player remover) {
        try {
            // Use FancyNpcs command to remove NPC
            plugin.getServer().dispatchCommand(plugin.getServer().getConsoleSender(), 
                "npc remove " + npcName);
            
            remover.sendMessage(plugin.getConfigManager().getPrefix() + 
                plugin.getLanguageManager().getMessage("npc-removed"));
            
            plugin.getLogger().info("Removed FancyNpcs NPC: " + npcName);
            
        } catch (Exception e) {
            plugin.getLogger().severe("Error removing NPC: " + e.getMessage());
            e.printStackTrace();
            remover.sendMessage(plugin.getConfigManager().getPrefix() + "§cError removing NPC: " + e.getMessage());
        }
    }
    
    private String getDisplayName(String mode) {
        // Return simple names without spaces for FancyNpcs compatibility
        switch (mode.toLowerCase()) {
            case "solo":
                return "Solo";
            case "duo":
                return "Duo";
            case "trio":
                return "Trio";
            case "squad":
                return "Squad";
            default:
                return "GameMode";
        }
    }
    
    public void removeNearestNPC(Location location) {
        ArmorStand nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        
        // Find nearest ArmorStand NPC within 5 blocks
        for (ArmorStand armorStand : location.getWorld().getEntitiesByClass(ArmorStand.class)) {
            if (npcModes.containsKey(armorStand.getUniqueId())) {
                double distance = armorStand.getLocation().distance(location);
                if (distance < nearestDistance && distance < 5.0) {
                    nearest = armorStand;
                    nearestDistance = distance;
                }
            }
        }
        
        if (nearest != null) {
            UUID npcId = nearest.getUniqueId();
            String mode = npcModes.remove(npcId);
            
            // Remove from config
            removeNPCFromConfig(npcId.toString());
            
            // Remove the ArmorStand
            nearest.remove();
            
            plugin.getLogger().info("Removed NPC for " + mode + " mode at " + 
                nearest.getLocation().getBlockY() + "," + 
                nearest.getLocation().getBlockZ());
        }
    }
    
    public void shutdown() {
        // Clean up NPC data
        npcModes.clear();
    }
    @EventHandler
    public void onArmorStandInteract(PlayerInteractAtEntityEvent event) {
        if (!(event.getRightClicked() instanceof ArmorStand)) {
            return;
        }
        ArmorStand armorStand = (ArmorStand) event.getRightClicked();
        UUID npcId = armorStand.getUniqueId();
        
        if (!npcModes.containsKey(npcId)) {
            return;
        }
        
        Player player = event.getPlayer();
        String mode = npcModes.get(npcId);
        
        GameMode gameMode;
        try {
            gameMode = GameMode.valueOf(mode.toUpperCase());
        } catch (IllegalArgumentException e) {
            player.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("npc-invalid-mode"));
            return;
        }
        
        // Cancel the event to prevent other interactions
        event.setCancelled(true);
        
        // Join the game
        plugin.getGameManager().joinGame(player, gameMode);
    }
    
    private void saveNPCToConfig(String npcId, String mode, Location location) {
        String path = "npcs." + npcId;
        npcConfig.set(path + ".mode", mode);
        npcConfig.set(path + ".world", location.getWorld().getName());
        npcConfig.set(path + ".x", location.getX());
        npcConfig.set(path + ".y", location.getY());
        npcConfig.set(path + ".z", location.getZ());
        npcConfig.set(path + ".yaw", location.getYaw());
        npcConfig.set(path + ".pitch", location.getPitch());
        
        try {
            npcConfig.save(npcConfigFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save NPC config: " + e.getMessage());
        }
    }
    
    private void loadNPCsFromConfig() {
        if (!npcConfig.contains("npcs")) {
            return;
        }
        
        for (String npcId : npcConfig.getConfigurationSection("npcs").getKeys(false)) {
            String path = "npcs." + npcId;
            String mode = npcConfig.getString(path + ".mode");
            
            if (mode != null) {
                try {
                    UUID uuid = UUID.fromString(npcId);
                    npcModes.put(uuid, mode);
                    plugin.getLogger().info("Loaded NPC " + npcId + " with mode " + mode + " from config");
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Invalid UUID in NPC config: " + npcId);
                }
            }
        }
    }
    
    private void removeNPCFromConfig(String npcId) {
        npcConfig.set("npcs." + npcId, null);
        
        try {
            npcConfig.save(npcConfigFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save NPC config: " + e.getMessage());
        }
    }
}
