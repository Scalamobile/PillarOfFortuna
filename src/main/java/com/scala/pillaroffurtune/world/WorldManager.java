package com.scala.pillaroffurtune.world;

import com.scala.pillaroffurtune.PillarOfFortune;
import com.scala.pillaroffurtune.game.GameMode;
import org.bukkit.*;
import org.bukkit.block.Biome;
import org.bukkit.generator.ChunkGenerator;

import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;

public class WorldManager {
    
    private final PillarOfFortune plugin;
    private final Set<World> gameWorlds;
    private final Map<GameMode, Queue<World>> preloadedWorlds;
    private final int MAX_PRELOADED_WORLDS = 10;
    private final int MAX_PRELOADED_WORLDS_SQUAD = 5; // Squad ha meno mondi precaricati
    private final int MIN_PRELOADED_WORLDS = 3;
    private boolean isGeneratingWorlds = false;
    
    public WorldManager(PillarOfFortune plugin) {
        this.plugin = plugin;
        this.gameWorlds = new HashSet<>();
        this.preloadedWorlds = new HashMap<>();
        
        // Initialize queues for each game mode
        for (GameMode mode : GameMode.values()) {
            preloadedWorlds.put(mode, new ConcurrentLinkedQueue<>());
        }
        
        // Start preloading worlds after plugin is fully loaded
        Bukkit.getScheduler().runTaskLater(plugin, this::startPreloadingWorlds, 20L); // 1 second delay
    }
    
    public World getPreloadedWorld(GameMode mode) {
        Queue<World> queue = preloadedWorlds.get(mode);
        World world = queue.poll();
        
        if (world != null) {
            plugin.getLogger().info("Using preloaded world for mode: " + mode + ". Remaining preloaded: " + queue.size());
            
            // Start generating new worlds if we're running low
            if (queue.size() < MIN_PRELOADED_WORLDS) {
                generateWorldsAsync(mode);
            }
            
            return world;
        }
        
        // Fallback: create world immediately if no preloaded worlds available
        plugin.getLogger().warning("No preloaded worlds available for mode: " + mode + ". Creating new world immediately.");
        return createGameWorldInternal(UUID.randomUUID().toString(), mode);
    }
    
    public World createGameWorld(String gameId, GameMode mode) {
        return createGameWorldInternal(gameId, mode);
    }
    
    private World createGameWorldInternal(String gameId, GameMode mode) {
        String worldName = "pof_game_" + gameId;
        
        // Create world directly in pof_worlds folder using a different approach
        File pofWorldsFolder = new File(Bukkit.getWorldContainer(), "pof_worlds");
        if (!pofWorldsFolder.exists()) {
            pofWorldsFolder.mkdirs();
            plugin.getLogger().info("Created pof_worlds directory for game worlds");
        }
        
        // Create the world folder directly in pof_worlds
        File worldFolder = new File(pofWorldsFolder, worldName);
        if (!worldFolder.exists()) {
            worldFolder.mkdirs();
        }
        
        // Use a modified world name that includes the pof_worlds path
        String fullWorldPath = "pof_worlds/" + worldName;
        
        WorldCreator creator = new WorldCreator(fullWorldPath);
        creator.type(WorldType.FLAT);
        creator.generateStructures(false);
        creator.generator(new FlatWorldGenerator());
        
        World world = creator.createWorld();
        
        // If the world was still created in root, move it immediately
        File rootWorldFolder = new File(Bukkit.getWorldContainer(), fullWorldPath);
        if (rootWorldFolder.exists() && !rootWorldFolder.equals(worldFolder)) {
            // Unload and move
            Bukkit.unloadWorld(world, true);
            if (rootWorldFolder.renameTo(worldFolder)) {
                plugin.getLogger().info("Moved world " + worldName + " to pof_worlds directory");
            }
            // Recreate with simple name
            creator = new WorldCreator(worldName);
            creator.type(WorldType.FLAT);
            creator.generateStructures(false);
            creator.generator(new FlatWorldGenerator());
            world = creator.createWorld();
        }
        
        world.setSpawnFlags(false, false);
        world.setKeepSpawnInMemory(false);
        world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
        world.setGameRule(GameRule.DO_WEATHER_CYCLE, false);
        world.setGameRule(GameRule.DO_MOB_SPAWNING, true);
        world.setGameRule(GameRule.ANNOUNCE_ADVANCEMENTS, false);
        world.setTime(6000); // Set to noon
        
        gameWorlds.add(world);
        
        // Final check to ensure world is in correct location
        forceWorldToPofWorlds(world, worldName);
        
        // Generate pillars and waiting area
        generatePillars(world, mode);
        generateWaitingArea(world);
        
        return world;
    }
    
    public java.util.List<Location> getPillarLocations(World world, GameMode mode) {
        java.util.List<Location> locations = new java.util.ArrayList<>();
        
        int maxPlayers = plugin.getConfigManager().getMaxPlayers(mode.name().toLowerCase());
        int height = plugin.getConfigManager().getPillarHeight();
        
        // Limita a massimo 10 pilastri
        int pillarCount = Math.min(maxPlayers, 10);
        
        return getPillarLocationsForPlayerCount(world, mode, pillarCount);
    }
    
    public java.util.List<Location> getPillarLocationsForPlayerCount(World world, GameMode mode, int actualPlayerCount) {
        // Ottieni sempre tutti i 10 pillar disponibili
        java.util.List<Location> allPillars = generateCircularPillarPositions(world, mode, 10);
        
        // Se ci sono 10 o più player, usa tutti i pillar
        if (actualPlayerCount >= 10) {
            if (plugin.getConfigManager().isDebugEnabled()) {
                plugin.getLogger().info("DEBUG: Using all 10 pillars for " + actualPlayerCount + " players");
            }
            return allPillars;
        }
        
        // Se ci sono meno di 10 player, seleziona i pillar più distanziati
        java.util.List<Location> selectedPillars = new java.util.ArrayList<>();
        
        // Calcola l'intervallo per distanziare i player
        int step = 10 / actualPlayerCount;
        int remainder = 10 % actualPlayerCount;
        
        if (plugin.getConfigManager().isDebugEnabled()) {
            plugin.getLogger().info("DEBUG: Selecting " + actualPlayerCount + " pillars from 10 available with step " + step);
        }
        
        // Seleziona pillar distanziati uniformemente
        for (int i = 0; i < actualPlayerCount; i++) {
            int pillarIndex = (i * step) % 10;
            
            // Distribuisci il remainder per una distribuzione più uniforme
            if (i < remainder) {
                pillarIndex = (pillarIndex + i) % 10;
            }
            
            selectedPillars.add(allPillars.get(pillarIndex));
            
            if (plugin.getConfigManager().isDebugEnabled()) {
                Location loc = allPillars.get(pillarIndex);
                plugin.getLogger().info("DEBUG: Selected pillar " + pillarIndex + " at (" + loc.getX() + ", " + loc.getZ() + ") for player " + (i + 1));
            }
        }
        
        return selectedPillars;
    }
    
    private void generatePillars(World world, GameMode mode) {
        int height = plugin.getConfigManager().getPillarHeight();
        Material pillarMaterial = plugin.getConfigManager().getPillarMaterial();

        // Genera sempre 10 pillar disposti in cerchio (come prima)
        java.util.List<Location> pillarLocations = generateCircularPillarPositions(world, mode, 10);
        
        if (plugin.getConfigManager().isDebugEnabled()) {
            plugin.getLogger().info("DEBUG: Generating 10 pillars in circle for mode " + mode);
        }
        
        // Genera i pilastri alle posizioni calcolate
        for (Location loc : pillarLocations) {
            generateSinglePillar(world, mode, loc, height, pillarMaterial);
        }
        
        if (plugin.getConfigManager().isDebugEnabled()) {
            plugin.getLogger().info("DEBUG: Generated " + pillarLocations.size() + " pillars in circular formation for mode " + mode);
        }
    }
    
    private java.util.List<Location> generateCircularPillarPositions(World world, GameMode mode, int pillarCount) {
        java.util.List<Location> locations = new java.util.ArrayList<>();
        int height = plugin.getConfigManager().getPillarHeight();
        
        // Usa un raggio fisso per la generazione dei pillar (sempre uguale)
        double radius = 20; // Raggio fisso per i pillar
        Location center = new Location(world, 0, 64, 0);
        
        // Genera le posizioni sul perimetro del cerchio
        double angleStep = 2 * Math.PI / pillarCount;
        for (int i = 0; i < pillarCount; i++) {
            double angle = i * angleStep;
            int x = (int) (center.getX() + radius * Math.cos(angle));
            int z = (int) (center.getZ() + radius * Math.sin(angle));
            
            // Add location on top of pillar
            if (mode == GameMode.SQUAD) {
                locations.add(new Location(world, x + 1.0, height + 1.1, z + 1.0)); // Center of 2x2 pillar
            } else {
                locations.add(new Location(world, x + 0.5, height + 1.1, z + 0.5)); // Center of 1x1 pillar
            }
        }
        
        return locations;
    }
    
    private void generateSinglePillar(World world, GameMode mode, Location loc, int height, Material pillarMaterial) {
        // Squad mode gets 2x2 pillars, other modes get 1x1
        if (mode == GameMode.SQUAD) {
            // Per Squad: spawn è a x+1.0, z+1.0, quindi il pillar 2x2 deve iniziare a x, z
            int x = (int) (loc.getX() - 1.0);
            int z = (int) (loc.getZ() - 1.0);
            
            // Build 2x2 pillar for Squad mode
            for (int dx = 0; dx < 2; dx++) {
                for (int dz = 0; dz < 2; dz++) {
                    for (int y = 0; y <= height; y++) {
                        world.getBlockAt(x + dx, y, z + dz).setType(pillarMaterial);
                    }
                }
            }
            if (plugin.getConfigManager().isDebugEnabled()) {
                plugin.getLogger().info("DEBUG: Generated 2x2 pillar at (" + x + "-" + (x+1) + ", 0-" + height + ", " + z + "-" + (z+1) + ") for Squad spawn at (" + loc.getX() + ", " + loc.getY() + ", " + loc.getZ() + ")");
            }
        } else {
            // Per altre modalità: spawn è a x+0.5, z+0.5, quindi il pillar deve essere a x, z
            int x = (int) (loc.getX() - 0.5);
            int z = (int) (loc.getZ() - 0.5);
            
            // Build single 1x1 pillar for other modes
            for (int y = 0; y <= height; y++) {
                world.getBlockAt(x, y, z).setType(pillarMaterial);
            }
            if (plugin.getConfigManager().isDebugEnabled()) {
                plugin.getLogger().info("DEBUG: Generated 1x1 pillar at (" + x + ", 0-" + height + ", " + z + ") for spawn at (" + loc.getX() + ", " + loc.getY() + ", " + loc.getZ() + ")");
            }
        }
    }
    
    private void generateWaitingArea(World world) {
        if (!plugin.getConfigManager().isWaitingAreaEnabled()) {
            return;
        }
        
        int size = plugin.getConfigManager().getWaitingAreaSize();
        Material glassMaterial = plugin.getConfigManager().getWaitingAreaMaterial();
        Location center = new Location(world, 0, 150, 0); // Alzato molto più in alto
        
        // Create glass cube
        int halfSize = size / 2;
        
        // Floor and ceiling
        for (int x = -halfSize; x <= halfSize; x++) {
            for (int z = -halfSize; z <= halfSize; z++) {
                world.getBlockAt(center.getBlockX() + x, center.getBlockY(), center.getBlockZ() + z)
                    .setType(glassMaterial);
                world.getBlockAt(center.getBlockX() + x, center.getBlockY() + size, center.getBlockZ() + z)
                    .setType(glassMaterial);
            }
        }
        
        // Walls
        for (int y = 1; y < size; y++) {
            // North and South walls
            for (int x = -halfSize; x <= halfSize; x++) {
                world.getBlockAt(center.getBlockX() + x, center.getBlockY() + y, center.getBlockZ() - halfSize)
                    .setType(glassMaterial);
                world.getBlockAt(center.getBlockX() + x, center.getBlockY() + y, center.getBlockZ() + halfSize)
                    .setType(glassMaterial);
            }
            
            // East and West walls
            for (int z = -halfSize + 1; z < halfSize; z++) {
                world.getBlockAt(center.getBlockX() - halfSize, center.getBlockY() + y, center.getBlockZ() + z)
                    .setType(glassMaterial);
                world.getBlockAt(center.getBlockX() + halfSize, center.getBlockY() + y, center.getBlockZ() + z)
                    .setType(glassMaterial);
            }
        }
        
        // Non piazzare più il letto - verrà dato nell'inventario
    }
    
    public void removeWaitingAreaGlass(World world) {
        if (world == null) {
            return;
        }
        
        int size = plugin.getConfigManager().getWaitingAreaSize();
        Location center = new Location(world, 0, 150, 0);
        int halfSize = size / 2;
        
        // Remove glass cube by setting blocks to AIR
        // Floor and ceiling
        for (int x = -halfSize; x <= halfSize; x++) {
            for (int z = -halfSize; z <= halfSize; z++) {
                world.getBlockAt(center.getBlockX() + x, center.getBlockY(), center.getBlockZ() + z)
                    .setType(Material.AIR);
                world.getBlockAt(center.getBlockX() + x, center.getBlockY() + size, center.getBlockZ() + z)
                    .setType(Material.AIR);
            }
        }
        
        // Walls
        for (int y = 1; y < size; y++) {
            // North and South walls
            for (int x = -halfSize; x <= halfSize; x++) {
                world.getBlockAt(center.getBlockX() + x, center.getBlockY() + y, center.getBlockZ() - halfSize)
                    .setType(Material.AIR);
                world.getBlockAt(center.getBlockX() + x, center.getBlockY() + y, center.getBlockZ() + halfSize)
                    .setType(Material.AIR);
            }
            
            // East and West walls
            for (int z = -halfSize + 1; z < halfSize; z++) {
                world.getBlockAt(center.getBlockX() - halfSize, center.getBlockY() + y, center.getBlockZ() + z)
                    .setType(Material.AIR);
                world.getBlockAt(center.getBlockX() + halfSize, center.getBlockY() + y, center.getBlockZ() + z)
                    .setType(Material.AIR);
            }
        }
    }
    
    private void forceWorldToPofWorlds(World world, String worldName) {
        try {
            File pofWorldsFolder = new File(Bukkit.getWorldContainer(), "pof_worlds");
            File targetFolder = new File(pofWorldsFolder, worldName);
            File rootFolder = new File(Bukkit.getWorldContainer(), worldName);
            File rootPofFolder = new File(Bukkit.getWorldContainer(), "pof_worlds");
            
            // Check for any world folders that might exist in root
            if (rootFolder.exists() && !targetFolder.exists()) {
                plugin.getLogger().info("Found world " + worldName + " in root, moving to pof_worlds...");
                
                // Unload world to move it safely
                Bukkit.unloadWorld(world, true);
                
                if (rootFolder.renameTo(targetFolder)) {
                    plugin.getLogger().info("Successfully moved world " + worldName + " to pof_worlds directory");
                } else {
                    plugin.getLogger().warning("Failed to move world " + worldName + " to pof_worlds directory");
                }
            }
            
            // Also check for pof_worlds folder created in root (from fullWorldPath)
            if (rootPofFolder.exists() && !rootPofFolder.equals(pofWorldsFolder)) {
                File nestedWorldFolder = new File(rootPofFolder, worldName);
                if (nestedWorldFolder.exists()) {
                    plugin.getLogger().info("Found nested pof_worlds structure, fixing...");
                    
                    // Move the world from root/pof_worlds/worldname to pof_worlds/worldname
                    if (nestedWorldFolder.renameTo(targetFolder)) {
                        plugin.getLogger().info("Fixed nested world structure for " + worldName);
                    }
                    
                    // Clean up empty nested pof_worlds folder
                    if (rootPofFolder.listFiles() == null || rootPofFolder.listFiles().length == 0) {
                        rootPofFolder.delete();
                        plugin.getLogger().info("Cleaned up empty nested pof_worlds folder");
                    }
                }
            }
            
            // Verify final location
            if (targetFolder.exists()) {
                if (plugin.getConfigManager().isDebugEnabled()) {
                    plugin.getLogger().info("DEBUG: World " + worldName + " confirmed in pof_worlds directory");
                }
            } else {
                plugin.getLogger().warning("World " + worldName + " not found in expected location!");
            }
            
        } catch (Exception e) {
            plugin.getLogger().warning("Error forcing world to pof_worlds: " + e.getMessage());
        }
    }
    
    public void deleteGameWorld(World world) {
        if (!gameWorlds.contains(world)) {
            return;
        }
        
        String worldName = world.getName();
        
        // Unload world
        Bukkit.unloadWorld(world, false);
        gameWorlds.remove(world);
        
        // Delete world folder - check pof_worlds first, then root as fallback
        File pofWorldsFolder = new File(Bukkit.getWorldContainer(), "pof_worlds");
        File worldFolder = new File(pofWorldsFolder, worldName);
        
        if (worldFolder.exists()) {
            deleteFolder(worldFolder);
            if (plugin.getConfigManager().isDebugEnabled()) {
                plugin.getLogger().info("DEBUG: Deleted world " + worldName + " from pof_worlds directory");
            }
        } else {
            // Fallback: check in root directory
            worldFolder = new File(Bukkit.getWorldContainer(), worldName);
            if (worldFolder.exists()) {
                deleteFolder(worldFolder);
                if (plugin.getConfigManager().isDebugEnabled()) {
                    plugin.getLogger().info("DEBUG: Deleted world " + worldName + " from root directory");
                }
            }
        }
    }
    
    private void deleteFolder(File folder) {
        if (folder.exists()) {
            File[] files = folder.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        deleteFolder(file);
                    } else {
                        file.delete();
                    }
                }
            }
            folder.delete();
        }
    }
    
    public void startPreloadingWorlds() {
        plugin.getLogger().info("Starting to preload worlds for all game modes...");
        
        // Generate worlds for all game modes with a delay between each mode
        generateWorldsForAllModes(0);
    }
    
    private void generateWorldsForAllModes(int modeIndex) {
        GameMode[] modes = GameMode.values();
        if (modeIndex >= modes.length) {
            plugin.getLogger().info("Completed preloading worlds for all game modes!");
            return;
        }
        
        GameMode currentMode = modes[modeIndex];
        
        // Generate worlds for current mode and then schedule next mode
        generateWorldsForMode(currentMode, () -> {
            // Schedule next mode generation after current mode is complete
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                generateWorldsForAllModes(modeIndex + 1);
            }, 100L); // 5 seconds delay between modes
        });
    }
    
    private void generateWorldsForMode(GameMode mode, Runnable onComplete) {
        if (isGeneratingWorlds) {
            // If already generating, schedule this for later
            Bukkit.getScheduler().runTaskLater(plugin, () -> generateWorldsForMode(mode, onComplete), 20L);
            return;
        }
        
        isGeneratingWorlds = true;
        
        Queue<World> queue = preloadedWorlds.get(mode);
        int currentCount = queue.size();
        int maxWorlds = (mode == GameMode.SQUAD) ? MAX_PRELOADED_WORLDS_SQUAD : MAX_PRELOADED_WORLDS;
        int toGenerate = maxWorlds - currentCount;
        
        if (toGenerate <= 0) {
            isGeneratingWorlds = false;
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }
        
        plugin.getLogger().info("Generating " + toGenerate + " worlds for mode: " + mode);
        
        // Generate worlds synchronously with delays to prevent server lag
        generateWorldsWithDelay(mode, queue, toGenerate, 0, onComplete);
    }
    
    private void generateWorldsAsync(GameMode mode) {
        generateWorldsForMode(mode, null);
    }
    
    private void generateWorldsWithDelay(GameMode mode, Queue<World> queue, int totalToGenerate, int currentIndex, Runnable onComplete) {
        if (currentIndex >= totalToGenerate) {
            plugin.getLogger().info("Completed generating worlds for mode: " + mode + ". Total preloaded: " + queue.size());
            isGeneratingWorlds = false;
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }
        
        // Generate one world synchronously
        String gameId = UUID.randomUUID().toString();
        World world = createGameWorldInternal(gameId, mode);
        queue.offer(world);
        
        plugin.getLogger().info("Generated preloaded world " + (currentIndex + 1) + "/" + totalToGenerate + " for mode: " + mode);
        
        // Schedule next world generation with delay (10 ticks = 0.5 seconds)
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            generateWorldsWithDelay(mode, queue, totalToGenerate, currentIndex + 1, onComplete);
        }, 10L);
    }
    
    // Overloaded method for backward compatibility
    private void generateWorldsWithDelay(GameMode mode, Queue<World> queue, int totalToGenerate, int currentIndex) {
        generateWorldsWithDelay(mode, queue, totalToGenerate, currentIndex, null);
    }
    
    public void cleanup() {
        plugin.getLogger().info("Starting world cleanup...");
        
        // Clean up all game worlds
        for (World world : new HashSet<>(gameWorlds)) {
            deleteGameWorld(world);
        }
        
        // Clean up preloaded worlds
        for (Queue<World> queue : preloadedWorlds.values()) {
            while (!queue.isEmpty()) {
                World world = queue.poll();
                if (world != null) {
                    deleteGameWorld(world);
                }
            }
        }
        
        // Clean up any remaining pof_game worlds in root directory
        cleanupRootGameWorlds();
        
        // Delete entire pof_worlds directory
        deletePofWorldsDirectory();
        
        plugin.getLogger().info("World cleanup completed!");
    }
    
    private void cleanupRootGameWorlds() {
        try {
            File rootContainer = Bukkit.getWorldContainer();
            File[] files = rootContainer.listFiles();
            
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory() && file.getName().startsWith("pof_game_")) {
                        plugin.getLogger().info("Cleaning up leftover world in root: " + file.getName());
                        deleteFolder(file);
                    }
                }
            }
            
            // Also clean up any nested pof_worlds folders in root
            File rootPofWorlds = new File(rootContainer, "pof_worlds");
            
            if (rootPofWorlds.exists() && rootPofWorlds.isDirectory()) {
                File[] pofFiles = rootPofWorlds.listFiles();
                if (pofFiles != null) {
                    for (File pofFile : pofFiles) {
                        if (pofFile.isDirectory() && pofFile.getName().startsWith("pof_game_")) {
                            plugin.getLogger().info("Cleaning up nested world: " + pofFile.getName());
                            deleteFolder(pofFile);
                        }
                    }
                }
            }
            
        } catch (Exception e) {
            plugin.getLogger().warning("Error cleaning up root game worlds: " + e.getMessage());
        }
    }
    
    private void deletePofWorldsDirectory() {
        try {
            File pofWorldsFolder = new File(Bukkit.getWorldContainer(), "pof_worlds");
            if (pofWorldsFolder.exists()) {
                plugin.getLogger().info("Deleting pof_worlds directory...");
                deleteFolder(pofWorldsFolder);
                plugin.getLogger().info("Successfully deleted pof_worlds directory!");
            } else {
                plugin.getLogger().info("pof_worlds directory does not exist, nothing to clean up.");
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Error deleting pof_worlds directory: " + e.getMessage());
        }
    }
    
    // Custom flat world generator
    private static class FlatWorldGenerator extends ChunkGenerator {
        @Override
        public ChunkData generateChunkData(World world, java.util.Random random, int x, int z, BiomeGrid biome) {
            ChunkData chunk = createChunkData(world);
            
            // No bedrock floor - completely empty world
            // Only set biome for all Y levels
            for (int i = 0; i < 16; i++) {
                for (int j = 0; j < 16; j++) {
                    for (int y = 0; y < world.getMaxHeight(); y++) {
                        biome.setBiome(i, y, j, Biome.PLAINS);
                    }
                }
            }
            
            return chunk;
        }
        
        @Override
        public boolean shouldGenerateNoise() {
            return false;
        }
        
        @Override
        public boolean shouldGenerateSurface() {
            return false;
        }
        
        @Override
        public boolean shouldGenerateBedrock() {
            return false;
        }
        
        @Override
        public boolean shouldGenerateCaves() {
            return false;
        }
        
        @Override
        public boolean shouldGenerateDecorations() {
            return false;
        }
        
        @Override
        public boolean shouldGenerateMobs() {
            return false;
        }
        
        @Override
        public boolean shouldGenerateStructures() {
            return false;
        }
    }
}
