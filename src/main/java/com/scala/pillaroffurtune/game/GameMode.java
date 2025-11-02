package com.scala.pillaroffurtune.game;

public enum GameMode {
    SOLO(1),
    DUO(2),
    TRIO(3),
    SQUAD(4);
    
    private final int teamSize;
    
    GameMode(int teamSize) {
        this.teamSize = teamSize;
    }
    
    public int getTeamSize() {
        return teamSize;
    }
    
    public static GameMode fromString(String mode) {
        try {
            return GameMode.valueOf(mode.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
