package com.scala.pillaroffurtune;

import com.scala.pillaroffurtune.commands.PofCommand;
import com.scala.pillaroffurtune.config.ConfigManager;
import com.scala.pillaroffurtune.database.DatabaseManager;
import com.scala.pillaroffurtune.game.GameManager;
import com.scala.pillaroffurtune.language.LanguageManager;
import com.scala.pillaroffurtune.listeners.PlayerListener;
import com.scala.pillaroffurtune.listeners.PlayerDeathListener;
import com.scala.pillaroffurtune.listeners.BedInteractListener;
import com.scala.pillaroffurtune.listeners.SpawnEggListener;
import com.scala.pillaroffurtune.listeners.PvPListener;
import com.scala.pillaroffurtune.listeners.SpectatorListener;
import com.scala.pillaroffurtune.listeners.LobbyListener;
import com.scala.pillaroffurtune.listeners.ChatListener;
import com.scala.pillaroffurtune.party.PartyManager;
import com.scala.pillaroffurtune.scoreboard.ScoreboardManager;
import com.scala.pillaroffurtune.npc.NPCManager;
import com.scala.pillaroffurtune.world.WorldManager;
import com.scala.pillaroffurtune.game.SetXpLevel;
import com.scala.pillaroffurtune.version.VersionChecker;
import org.bstats.bukkit.Metrics;
import org.bstats.charts.SimplePie;
import org.bukkit.plugin.java.JavaPlugin;

public class PillarOfFortune extends JavaPlugin {
    
    private static PillarOfFortune instance;
    private ConfigManager configManager;
    private LanguageManager languageManager;
    private DatabaseManager databaseManager;
    private GameManager gameManager;
    private PartyManager partyManager;
    private ScoreboardManager scoreboardManager;
    private NPCManager npcManager;
    private WorldManager worldManager;
    private SetXpLevel setXpLevel;
    
    @Override
    public void onEnable() {
        instance = this;
        
        // Display ASCII art
        getLogger().info("");
        getLogger().info(" ██████╗  ██████╗ ███████╗");
        getLogger().info(" ██╔══██╗██╔═══██╗██╔════╝");
        getLogger().info(" ██████╔╝██║   ██║█████╗  ");
        getLogger().info(" ██╔═══╝ ██║   ██║██╔══╝  ");
        getLogger().info(" ██║     ╚██████╔╝██║     ");
        getLogger().info(" ╚═╝      ╚═════╝ ╚═╝     ");
        getLogger().info("");
        getLogger().info("    Pillar of Fortune made by Scalamobile v" + getDescription().getVersion());
        getLogger().info("");
        
        // Initialize managers
        this.configManager = new ConfigManager(this);
        this.languageManager = new LanguageManager(this);
        this.databaseManager = new DatabaseManager(this);
        this.worldManager = new WorldManager(this);
        this.gameManager = new GameManager(this);
        this.partyManager = new PartyManager(this);
        this.scoreboardManager = new ScoreboardManager(this);
        this.npcManager = new NPCManager(this);
        this.setXpLevel = new SetXpLevel(this);

        //check version update
        VersionChecker.checkVersion();

        // Load configuration
        configManager.loadConfig();
        
        // Load languages
        languageManager.loadLanguages();
        
        // Initialize database
        databaseManager.initialize();
        
        // NPCs are now loaded automatically during NPCManager initialization
        
        // Set lobby world settings (always day, no weather)
        setupLobbyWorld();
        
        // Register commands
        getCommand("pof").setExecutor(new PofCommand(this));
        
        // Register listeners
        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerDeathListener(this), this);
        getServer().getPluginManager().registerEvents(new BedInteractListener(this), this);
        getServer().getPluginManager().registerEvents(new SpawnEggListener(this), this);
        getServer().getPluginManager().registerEvents(new PvPListener(this), this);
        getServer().getPluginManager().registerEvents(new SpectatorListener(this), this);
        getServer().getPluginManager().registerEvents(new LobbyListener(this), this);
        getServer().getPluginManager().registerEvents(new ChatListener(this), this);
        getServer().getPluginManager().registerEvents(setXpLevel, this);
        
        // Initialize bStats metrics
        initializeBStats();
        
        getLogger().info("✓ PillarOfFortune has been enabled successfully!");
    }
    
    @Override
    public void onDisable() {
        // Save data and cleanup
        if (gameManager != null) {
            gameManager.shutdown();
        }
        if (worldManager != null) {
            worldManager.cleanup();
        }
        if (databaseManager != null) {
            databaseManager.close();
        }
        if (npcManager != null) {
            npcManager.shutdown();
        }
        
        // Display shutdown ASCII art
        getLogger().info("");
        getLogger().info(" ██████╗  ██████╗ ███████╗");
        getLogger().info(" ██╔══██╗██╔═══██╗██╔════╝");
        getLogger().info(" ██████╔╝██║   ██║█████╗  ");
        getLogger().info(" ██╔═══╝ ██║   ██║██╔══╝  ");
        getLogger().info(" ██║     ╚██████╔╝██║     ");
        getLogger().info(" ╚═╝      ╚═════╝ ╚═╝     ");
        getLogger().info("");
        getLogger().info("    Pillar of Fortune made by Scalamobile v" + getDescription().getVersion());
        getLogger().info("✗ Plugin disabled successfully! Thanks for using POF!");
        getLogger().info("");
    }
    
    public static PillarOfFortune getInstance() {
        return instance;
    }
    
    public ConfigManager getConfigManager() {
        return configManager;
    }
    
    public LanguageManager getLanguageManager() {
        return languageManager;
    }
    
    public GameManager getGameManager() {
        return gameManager;
    }
    
    public PartyManager getPartyManager() {
        return partyManager;
    }
    
    public ScoreboardManager getScoreboardManager() {
        return scoreboardManager;
    }
    
    public NPCManager getNPCManager() {
        return npcManager;
    }
    
    public WorldManager getWorldManager() {
        return worldManager;
    }
    
    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }
    
    private void setupLobbyWorld() {
        // Get default world (lobby)
        org.bukkit.World lobbyWorld = getServer().getWorlds().get(0);
        if (lobbyWorld != null) {
            // Disable daylight cycle (always day)
            lobbyWorld.setGameRule(org.bukkit.GameRule.DO_DAYLIGHT_CYCLE, false);
            lobbyWorld.setTime(6000); // Set to day (6000 = noon)
            
            // Disable weather
            lobbyWorld.setGameRule(org.bukkit.GameRule.DO_WEATHER_CYCLE, false);
            lobbyWorld.setStorm(false);
            lobbyWorld.setThundering(false);
        }
    }
    
    private void initializeBStats() {
        try {
            // Plugin ID from bStats (you need to register your plugin on bstats.org)
            // For now using a placeholder ID - replace with your actual plugin ID
            int pluginId = 27459; // Replace with your actual plugin ID from bstats.org
            Metrics metrics = new Metrics(this, pluginId);
            
            // Add basic custom charts
            addBasicCharts(metrics);
            
            getLogger().info("✓ bStats metrics initialized successfully!");
        } catch (Exception e) {
            getLogger().warning("Failed to initialize bStats: " + e.getMessage());
        }
    }
    
    private void addBasicCharts(Metrics metrics) {
        // Chart 1: Language distribution
        metrics.addCustomChart(new SimplePie("language", () -> 
            configManager != null ? configManager.getLanguage() : "en"
        ));
        
        // Chart 2: Database type
        metrics.addCustomChart(new SimplePie("database_type", () -> 
            configManager != null ? configManager.getDatabaseType() : "SQLITE"
        ));
        
        // Chart 3: Server version
        metrics.addCustomChart(new SimplePie("server_version", () -> 
            getServer().getVersion()
        ));
    }
}
