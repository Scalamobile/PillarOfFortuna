package com.scala.pillaroffurtune.data;

import java.util.UUID;

public class PlayerData {
    
    private final UUID playerId;
    private static int wins;
    private int losses;
    private int level;
    private int experience;
    
    public PlayerData(UUID playerId) {
        this.playerId = playerId;
        this.wins = 0;
        this.losses = 0;
        this.level = 1;
        this.experience = 0;
    }
    
    public void addWin() {
        wins++;
        addExperience(100); // Give 100 XP for a win
    }
    
    public void addLoss() {
        losses++;
        addExperience(25); // Give 25 XP for participation
    }
    
    public void addExperience(int exp) {
        experience += exp;
        checkLevelUp();
    }
    
    private void checkLevelUp() {
        int requiredExp = getRequiredExperience(level);
        if (experience >= requiredExp) {
            level++;
            experience -= requiredExp;
            // Could trigger level up effects here
        }
    }
    
    private int getRequiredExperience(int level) {
        return level * 500; // 500 XP per level
    }
    
    // Getters
    public UUID getPlayerId() { return playerId; }
    public static int getWins() { return wins; }
    public int getLosses() { return losses; }
    public int getLevel() { return level; }
    public int getExperience() { return experience; }
    
    // Setters (for database loading)
    public void setWins(int wins) { this.wins = wins; }
    public void setLosses(int losses) { this.losses = losses; }
    public void setLevel(int level) { this.level = level; }
    public void setExperience(int experience) { this.experience = experience; }
}
