package com.legionmod.thelegion.entity;

/** Clase del legionario: vida, velocidad y resistencia al empuje. */
public enum SoldierClass {
    KNIGHT(40.0D, 0.28D, 0.3D),      // caballero: mucha vida, escudo
    ARCHER(24.0D, 0.32D, 0.0D),      // arquero: dispara flechas desde lejos
    SPEARMAN(32.0D, 0.30D, 0.1D);    // lancero: mayor alcance cuerpo a cuerpo

    public final double health;
    public final double speed;
    public final double knockbackResistance;

    SoldierClass(double health, double speed, double knockbackResistance) {
        this.health = health;
        this.speed = speed;
        this.knockbackResistance = knockbackResistance;
    }
}
