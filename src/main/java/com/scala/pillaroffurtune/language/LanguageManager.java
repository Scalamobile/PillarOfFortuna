package com.scala.pillaroffurtune.language;

import com.scala.pillaroffurtune.PillarOfFortune;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class LanguageManager {
    
    private final PillarOfFortune plugin;
    private final Map<String, FileConfiguration> languages;
    private String currentLanguage;
    
    public LanguageManager(PillarOfFortune plugin) {
        this.plugin = plugin;
        this.languages = new HashMap<>();
        this.currentLanguage = "en"; // Default to English
    }
    
    public void loadLanguages() {
        // Create languages folder if it doesn't exist
        File languagesFolder = new File(plugin.getDataFolder(), "languages");
        if (!languagesFolder.exists()) {
            languagesFolder.mkdirs();
        }
        
        // Load default language files from resources
        loadLanguageFile("en");
        loadLanguageFile("it");
        
        // Set current language from config
        this.currentLanguage = plugin.getConfigManager().getConfig().getString("language", "en");
        
        plugin.getLogger().info("Loaded language system. Current language: " + currentLanguage);
        
        // Language system loaded successfully
    }
    
    private void loadLanguageFile(String languageCode) {
        File languageFile = new File(plugin.getDataFolder(), "languages/" + languageCode + ".yml");
        
        // Save default file from resources if it doesn't exist
        if (!languageFile.exists()) {
            plugin.saveResource("languages/" + languageCode + ".yml", false);
        }
        
        // Load the language file
        FileConfiguration langConfig = YamlConfiguration.loadConfiguration(languageFile);
        
        // Load defaults from resources
        InputStream defConfigStream = plugin.getResource("languages/" + languageCode + ".yml");
        if (defConfigStream != null) {
            YamlConfiguration defConfig = YamlConfiguration.loadConfiguration(
                new InputStreamReader(defConfigStream, StandardCharsets.UTF_8));
            langConfig.setDefaults(defConfig);
        }
        
        languages.put(languageCode, langConfig);
        plugin.getLogger().info("Loaded language file: " + languageCode + ".yml");
    }
    
    public String getMessage(String key) {
        if (plugin.getConfigManager().isDebugEnabled()) {
            plugin.getLogger().info("DEBUG: getMessage without replacements called - key: " + key);
        }
        return getMessage(key, currentLanguage);
    }
    
    public String getMessage(String key, String languageCode) {
        FileConfiguration langConfig = languages.get(languageCode);
        if (langConfig == null) {
            langConfig = languages.get("en"); // Fallback to English
        }
        
        if (langConfig == null) {
            return "§cLanguage file not found: " + key;
        }
        
        String message = langConfig.getString(key);
        if (message == null) {
            // Try fallback to English if key not found in current language
            if (!languageCode.equals("en")) {
                FileConfiguration enConfig = languages.get("en");
                if (enConfig != null) {
                    message = enConfig.getString(key);
                }
            }
            
            if (message == null) {
                return "§cMessage not found: " + key;
            }
        }
        
        return ChatColor.translateAlternateColorCodes('&', message);
    }
    
    public String getMessageWithReplacements(String key, String... replacements) {
        if (plugin.getConfigManager().isDebugEnabled()) {
            plugin.getLogger().info("DEBUG: getMessageWithReplacements called - key: " + key + ", replacements count: " + replacements.length);
        }
        
        // Get the raw message directly without calling other getMessage methods
        FileConfiguration langConfig = languages.get(currentLanguage);
        if (langConfig == null) {
            langConfig = languages.get("en"); // Fallback to English
        }
        
        if (langConfig == null) {
            return "§cLanguage file not found: " + key;
        }
        
        String message = langConfig.getString(key);
        if (message == null) {
            // Try fallback to English if key not found in current language
            if (!currentLanguage.equals("en")) {
                FileConfiguration enConfig = languages.get("en");
                if (enConfig != null) {
                    message = enConfig.getString(key);
                }
            }
            
            if (message == null) {
                return "§cMessage not found: " + key;
            }
        }
        
        // Apply color codes
        message = ChatColor.translateAlternateColorCodes('&', message);
        
        // Debug logging if enabled
        if (plugin.getConfigManager().isDebugEnabled()) {
            plugin.getLogger().info("DEBUG: getMessage - key: " + key + ", original: " + message);
            for (int i = 0; i < replacements.length; i++) {
                plugin.getLogger().info("DEBUG: replacement[" + i + "]: " + replacements[i]);
            }
        }
        
        // Check if message contains placeholders but no replacements provided
        if (replacements.length == 0 && message.contains("{0}")) {
            plugin.getLogger().warning("WARNING: Message '" + key + "' contains {0} placeholder but no replacements provided!");
            plugin.getLogger().warning("Message: " + message);
        }
        
        // Replace placeholders {0}, {1}, {2}, etc.
        for (int i = 0; i < replacements.length; i++) {
            String placeholder = "{" + i + "}";
            String replacement = replacements[i];
            if (replacement == null) {
                replacement = "null";
                plugin.getLogger().warning("WARNING: Null replacement for placeholder " + placeholder + " in message: " + key);
            }
            message = message.replace(placeholder, replacement);
            
            if (plugin.getConfigManager().isDebugEnabled()) {
                plugin.getLogger().info("DEBUG: Replaced " + placeholder + " with " + replacement + " -> " + message);
            }
        }
        
        // Check if there are still unreplaced placeholders
        if (message.contains("{") && message.contains("}")) {
            plugin.getLogger().warning("WARNING: Message '" + key + "' still contains unreplaced placeholders: " + message);
        }
        
        return message;
    }
    
    // Compatibility method that delegates to getMessageWithReplacements
    public String getMessage(String key, String... replacements) {
        return getMessageWithReplacements(key, replacements);
    }
    
    public void setLanguage(String languageCode) {
        if (languages.containsKey(languageCode)) {
            this.currentLanguage = languageCode;
            plugin.getConfigManager().getConfig().set("language", languageCode);
            plugin.saveConfig();
            plugin.getLogger().info("Language changed to: " + languageCode);
        } else {
            plugin.getLogger().warning("Language not found: " + languageCode);
        }
    }
    
    public String getCurrentLanguage() {
        return currentLanguage;
    }
    
    public boolean isLanguageAvailable(String languageCode) {
        return languages.containsKey(languageCode);
    }
    
    public void reloadLanguages() {
        languages.clear();
        loadLanguages();
    }
}
