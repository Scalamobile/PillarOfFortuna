package com.scala.pillaroffurtune.commands;

import com.scala.pillaroffurtune.PillarOfFortune;
import com.scala.pillaroffurtune.game.GameMode;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class PofCommand implements CommandExecutor, TabCompleter {
    
    private final PillarOfFortune plugin;
    
    public PofCommand(PillarOfFortune plugin) {
        this.plugin = plugin;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }
        
        String subCommand = args[0].toLowerCase();
        
        switch (subCommand) {
            case "setlobby":
                return handleSetLobby(sender);
            case "lobby":
                return handleLobby(sender);
            case "reload":
                return handleReload(sender);
            case "party":
                return handleParty(sender, args);
            case "join":
                return handleJoin(sender, args);
            case "npc":
                return handleNPC(sender, args);
            case "build":
                return handleBuild(sender);
            default:
                sendHelp(sender);
                return true;
        }
    }
    
    private boolean handleSetLobby(CommandSender sender) {
        if (!sender.hasPermission("pillaroffurtune.setlobby")) {
            sender.sendMessage(plugin.getLanguageManager().getMessage("no-permission"));
            return true;
        }
        
        if (!(sender instanceof Player)) {
            sender.sendMessage(plugin.getLanguageManager().getMessage("player-only"));
            return true;
        }
        
        Player player = (Player) sender;
        plugin.getConfigManager().setLobbyLocation(player.getLocation());
        player.sendMessage(plugin.getConfigManager().getPrefix() + 
            plugin.getLanguageManager().getMessage("lobby-set"));
        return true;
    }
    
    private boolean handleLobby(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(plugin.getLanguageManager().getMessage("player-only"));
            return true;
        }
        
        Player player = (Player) sender;
        player.teleport(plugin.getConfigManager().getLobbyLocation());
        return true;
    }
    
    private boolean handleReload(CommandSender sender) {
        if (!sender.hasPermission("pillaroffurtune.reload")) {
            sender.sendMessage(plugin.getLanguageManager().getMessage("no-permission"));
            return true;
        }
        
        try {
            // Reload configuration
            plugin.getConfigManager().reloadConfig();
            
            // Update all scoreboards with new config
            plugin.getScoreboardManager().updateAllScoreboards();
            
            // Send success message
            sender.sendMessage(plugin.getConfigManager().getPrefix() + 
                plugin.getLanguageManager().getMessage("config-reloaded"));
            
            // Log reload action
            plugin.getLogger().info("Configuration reloaded by " + sender.getName());
            
        } catch (Exception e) {
            sender.sendMessage(plugin.getLanguageManager().getMessage("config-reload-error", e.getMessage()));
            plugin.getLogger().severe("Error during reload: " + e.getMessage());
            e.printStackTrace();
        }
        
        return true;
    }
    
    private boolean handleParty(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(plugin.getLanguageManager().getMessage("player-only"));
            return true;
        }
        
        Player player = (Player) sender;
        
        if (args.length < 2) {
            sendPartyHelp(player);
            return true;
        }
        
        String partyCommand = args[1].toLowerCase();
        
        switch (partyCommand) {
            case "create":
                plugin.getPartyManager().createParty(player);
                break;
            case "disband":
                plugin.getPartyManager().disbandParty(player);
                break;
            case "invite":
                if (args.length < 3) {
                    player.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("usage-party-invite"));
                    return true;
                }
                Player target = plugin.getServer().getPlayer(args[2]);
                if (target != null) {
                    plugin.getPartyManager().invitePlayer(player, target);
                } else {
                    player.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("player-not-found"));
                }
                break;
            case "accept":
                plugin.getPartyManager().acceptInvite(player);
                break;
            case "decline":
                plugin.getPartyManager().declineInvite(player);
                break;
            case "leave":
                plugin.getPartyManager().leaveParty(player);
                break;
            case "kick":
                if (args.length < 3) {
                    player.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("usage-party-kick"));
                    return true;
                }
                Player kickTarget = plugin.getServer().getPlayer(args[2]);
                if (kickTarget != null) {
                    plugin.getPartyManager().kickPlayer(player, kickTarget);
                } else {
                    player.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("player-not-found"));
                }
                break;
            case "list":
                plugin.getPartyManager().listPartyMembers(player);
                break;
            default:
                sendPartyHelp(player);
                break;
        }
        
        return true;
    }
    
    private boolean handleJoin(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(plugin.getLanguageManager().getMessage("player-only"));
            return true;
        }
        
        if (args.length < 2) {
            sender.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("usage-join"));
            return true;
        }
        
        Player player = (Player) sender;
        String modeString = args[1].toLowerCase();
        
        GameMode mode;
        try {
            mode = GameMode.valueOf(modeString.toUpperCase());
        } catch (IllegalArgumentException e) {
            player.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("invalid-game-mode"));
            return true;
        }
        
        plugin.getGameManager().joinGame(player, mode);
        return true;
    }
    
    private boolean handleNPC(CommandSender sender, String[] args) {
        if (!sender.hasPermission("pillaroffurtune.npc")) {
            sender.sendMessage(plugin.getLanguageManager().getMessage("no-permission"));
            return true;
        }
        
        if (!(sender instanceof Player)) {
            sender.sendMessage(plugin.getLanguageManager().getMessage("player-only"));
            return true;
        }
        
        Player player = (Player) sender;
        
        if (args.length < 3) {
            player.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("usage-npc"));
            return true;
        }
        
        String npcCommand = args[1].toLowerCase();
        String mode = args[2].toLowerCase();
        
        if (!Arrays.asList("solo", "duo", "trio", "squad").contains(mode)) {
            player.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("invalid-npc-mode"));
            return true;
        }
        
        switch (npcCommand) {
            case "add":
                plugin.getNPCManager().createNPC(player.getLocation(), mode, player);
                break;
            case "remove":
                // For remove, we need the NPC name. For now, let's use a simple approach
                if (args.length < 4) {
                    player.sendMessage(plugin.getConfigManager().getPrefix() + "§cUsage: /pof npc remove <npc_name>");
                    return true;
                }
                String npcName = args[3];
                plugin.getNPCManager().removeNPC(npcName, player);
                break;
            default:
                player.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("usage-npc"));
                break;
        }
        
        return true;
    }
    
    private void sendHelp(CommandSender sender) {
        sender.sendMessage(plugin.getLanguageManager().getMessage("command-help-header"));
        
        // Show setlobby only to operators
        if (sender.hasPermission("pillaroffurtune.setlobby")) {
            sender.sendMessage(plugin.getLanguageManager().getMessage("command-setlobby"));
        }
        
        sender.sendMessage(plugin.getLanguageManager().getMessage("command-lobby"));
        
        // Show reload only to operators
        if (sender.hasPermission("pillaroffurtune.reload")) {
            sender.sendMessage(plugin.getLanguageManager().getMessage("command-reload"));
        }
        
        sender.sendMessage(plugin.getLanguageManager().getMessage("command-party"));
        sender.sendMessage(plugin.getLanguageManager().getMessage("command-join"));
        
        // Show npc only to operators
        if (sender.hasPermission("pillaroffurtune.npc")) {
            sender.sendMessage(plugin.getLanguageManager().getMessage("command-npc"));
        }
        
        // Show build command only to operators
        if (sender.hasPermission("pillaroffurtune.build")) {
            sender.sendMessage(plugin.getLanguageManager().getMessage("command-build"));
        }
    }
    
    private boolean handleBuild(CommandSender sender) {
        if (!sender.hasPermission("pillaroffurtune.build")) {
            sender.sendMessage(plugin.getLanguageManager().getMessage("no-permission"));
            return true;
        }
        
        if (!(sender instanceof Player)) {
            sender.sendMessage(plugin.getLanguageManager().getMessage("player-only"));
            return true;
        }
        
        Player player = (Player) sender;
        
        // Toggle build mode for the player
        if (plugin.getGameManager().isBuildMode(player)) {
            plugin.getGameManager().setBuildMode(player, false);
            player.sendMessage(plugin.getConfigManager().getPrefix() + 
                plugin.getLanguageManager().getMessage("build-mode-disabled"));
        } else {
            plugin.getGameManager().setBuildMode(player, true);
            player.sendMessage(plugin.getConfigManager().getPrefix() + 
                plugin.getLanguageManager().getMessage("build-mode-enabled"));
        }
        
        return true;
    }
    
    private void sendPartyHelp(Player player) {
        player.sendMessage(plugin.getLanguageManager().getMessage("party-help-header"));
        player.sendMessage(plugin.getLanguageManager().getMessage("party-create"));
        player.sendMessage(plugin.getLanguageManager().getMessage("party-disband"));
        player.sendMessage(plugin.getLanguageManager().getMessage("party-invite"));
        player.sendMessage(plugin.getLanguageManager().getMessage("party-accept"));
        player.sendMessage(plugin.getLanguageManager().getMessage("party-decline"));
        player.sendMessage(plugin.getLanguageManager().getMessage("party-leave"));
        player.sendMessage(plugin.getLanguageManager().getMessage("party-kick"));
        player.sendMessage(plugin.getLanguageManager().getMessage("party-list"));
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        
        if (args.length == 1) {
            completions.addAll(Arrays.asList("setlobby", "lobby", "reload", "party", "join", "npc"));
        } else if (args.length == 2) {
            switch (args[0].toLowerCase()) {
                case "party":
                    completions.addAll(Arrays.asList("create", "disband", "invite", "accept", "decline", "leave", "kick", "list"));
                    break;
                case "join":
                    completions.addAll(Arrays.asList("Solo", "Duo", "Trio", "Squad"));
                    break;
                case "npc":
                    completions.addAll(Arrays.asList("add", "remove"));
                    break;
            }
        } else if (args.length == 3) {
            if (args[0].equalsIgnoreCase("npc")) {
                completions.addAll(Arrays.asList("solo", "duo", "trio", "squad"));
            }
        }
        
        return completions;
    }
}
