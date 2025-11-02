package com.scala.pillaroffurtune.party;

import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.Set;

public class Party {
    
    private final Player leader;
    private final Set<Player> members;
    private final int maxSize;
    
    public Party(Player leader) {
        this.leader = leader;
        this.members = new HashSet<>();
        this.members.add(leader);
        this.maxSize = 8; // Maximum party size
    }
    
    public boolean addMember(Player player) {
        if (members.size() >= maxSize) {
            return false;
        }
        return members.add(player);
    }
    
    public boolean removeMember(Player player) {
        if (player.equals(leader)) {
            return false; // Cannot remove leader
        }
        return members.remove(player);
    }
    
    public boolean isLeader(Player player) {
        return leader.equals(player);
    }
    
    public boolean isMember(Player player) {
        return members.contains(player);
    }
    
    public Player getLeader() {
        return leader;
    }
    
    public Set<Player> getMembers() {
        return new HashSet<>(members);
    }
    
    public int getSize() {
        return members.size();
    }
    
    public boolean isFull() {
        return members.size() >= maxSize;
    }
    
    public void broadcast(String message) {
        for (Player member : members) {
            member.sendMessage(message);
        }
    }
}
