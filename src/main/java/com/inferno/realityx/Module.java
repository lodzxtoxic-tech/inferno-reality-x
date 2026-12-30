package com.inferno.realityx;

public enum Module {
    CPS("PvP", "CPS counter"), REACH("PvP", "Crosshair distance"), COMBO("PvP", "Combo counter"),
    COOLDOWN("PvP", "Attack cooldown"), ARMOR("PvP", "Armor durability"), TOTEMS("PvP", "Totem counter"),
    POTIONS("PvP", "Potion timers"), SPRINT("Movement", "Auto sprint (singleplayer)"),
    FALL("Movement", "Fall distance"), SPEED("Movement", "Speed + facing"),
    FPS("Performance", "FPS + memory"), COORDS("World", "Coordinates + biome"), MARKS("World", "Waypoints + death point"),
    LANDING("Movement", "Height above ground"), CLUTCH("Movement", "Clutch score"),
    CROSSHAIR("PvP", "Custom crosshair"),
    SHIELD("PvP", "Shield trainer"), MACE("PvP", "Mace trainer"), CRYSTAL("PvP", "Crystal trainer");

    final String category, label;
    Module(String category, String label) { this.category = category; this.label = label; }
}
