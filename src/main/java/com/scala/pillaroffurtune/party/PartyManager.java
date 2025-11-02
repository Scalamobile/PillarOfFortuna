package com.scala.pillaroffurtune.party;

import com.scala.pillaroffurtune.PillarOfFortune;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;

public class PartyManager {
    
    private final PillarOfFortune plugin;
    private final Map<Player, Party> playerParties;
    private final Map<Player, Player> pendingInvites; // invited -> inviter
    
    public PartyManager(PillarOfFortune plugin) {
        this.plugin = plugin;
        this.playerParties = new HashMap<>();
        this.pendingInvites = new HashMap<>();
    }
    
    public void createParty(Player leader) {
        if (hasParty(leader)) {
            leader.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("already-in-party"));
            return;
        }
        
        Party party = new Party(leader);
        playerParties.put(leader, party);
        
        leader.sendMessage(plugin.getConfigManager().getPrefix() + 
            plugin.getLanguageManager().getMessage("party-created"));
    }
    
    public void disbandParty(Player leader) {
        Party party = playerParties.get(leader);
        if (party == null) {
            leader.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("no-party"));
            return;
        }
        
        if (!party.isLeader(leader)) {
            leader.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("only-leader-disband"));
            return;
        }
        
        // Remove all members from party mapping
        for (Player member : party.getMembers()) {
            playerParties.remove(member);
        }
        
        party.broadcast(plugin.getConfigManager().getPrefix() + 
            plugin.getLanguageManager().getMessage("party-disbanded"));
    }
    
    public void invitePlayer(Player inviter, Player invited) {
        if (!hasParty(inviter)) {
            inviter.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("no-party"));
            return;
        }
        
        Party party = playerParties.get(inviter);
        if (!party.isLeader(inviter)) {
            inviter.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("only-leader-invite"));
            return;
        }
        
        if (hasParty(invited)) {
            inviter.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("player-already-in-party"));
            return;
        }
        
        if (party.isFull()) {
            inviter.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("party-full"));
            return;
        }
        
        pendingInvites.put(invited, inviter);
        
        inviter.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("party-invite-sent", invited.getName()));
        invited.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("party-invite-received", inviter.getName()));
        invited.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("party-invite-commands"));
    }
    
    public void acceptInvite(Player player) {
        Player inviter = pendingInvites.remove(player);
        if (inviter == null) {
            player.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("no-pending-invites"));
            return;
        }
        
        Party party = playerParties.get(inviter);
        if (party == null) {
            player.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("party-no-longer-exists"));
            return;
        }
        
        if (party.isFull()) {
            player.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("party-now-full"));
            return;
        }
        
        party.addMember(player);
        playerParties.put(player, party);
        
        party.broadcast(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("player-joined-party", player.getName()));
        player.sendMessage(plugin.getConfigManager().getPrefix() + 
            plugin.getLanguageManager().getMessage("party-joined", inviter.getName()));
    }
    
    public void declineInvite(Player player) {
        Player inviter = pendingInvites.remove(player);
        if (inviter == null) {
            player.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("no-pending-invites"));
            return;
        }
        
        inviter.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("invite-declined-sender", player.getName()));
        player.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("invite-declined-receiver"));
    }
    
    public void leaveParty(Player player) {
        Party party = playerParties.get(player);
        if (party == null) {
            player.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("not-in-party"));
            return;
        }
        
        if (party.isLeader(player)) {
            disbandParty(player);
            return;
        }
        
        party.removeMember(player);
        playerParties.remove(player);
        
        party.broadcast(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("player-left-party", player.getName()));
        player.sendMessage(plugin.getConfigManager().getPrefix() + 
            plugin.getLanguageManager().getMessage("party-left"));
    }
    
    public void kickPlayer(Player kicker, Player target) {
        Party party = playerParties.get(kicker);
        if (party == null) {
            kicker.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("no-party"));
            return;
        }
        
        if (!party.isLeader(kicker)) {
            kicker.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("only-leader-kick"));
            return;
        }
        
        if (!party.isMember(target)) {
            kicker.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("player-not-in-party"));
            return;
        }
        
        if (party.isLeader(target)) {
            kicker.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("cannot-kick-yourself"));
            return;
        }
        
        party.removeMember(target);
        playerParties.remove(target);
        
        party.broadcast(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("player-kicked", target.getName()));
        target.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("you-were-kicked"));
    }
    
    public void listPartyMembers(Player player) {
        Party party = playerParties.get(player);
        if (party == null) {
            player.sendMessage(plugin.getConfigManager().getPrefix() + plugin.getLanguageManager().getMessage("not-in-party"));
            return;
        }
        
        player.sendMessage(plugin.getLanguageManager().getMessage("party-members-header", String.valueOf(party.getSize())));
        for (Player member : party.getMembers()) {
            String prefix = party.isLeader(member) ? plugin.getLanguageManager().getMessage("party-leader-prefix") : plugin.getLanguageManager().getMessage("party-member-prefix");
            player.sendMessage(prefix + member.getName());
        }
    }
    
    public boolean hasParty(Player player) {
        return playerParties.containsKey(player);
    }
    
    public Party getParty(Player player) {
        return playerParties.get(player);
    }
}
