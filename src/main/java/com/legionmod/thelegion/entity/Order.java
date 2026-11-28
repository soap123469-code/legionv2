package com.legionmod.thelegion.entity;

/** Ordenes del legionario. */
public enum Order {
    FOLLOW,   // te sigue y te defiende
    HOLD,     // mantiene la posicion y solo ataca a quien se acerca
    GUARD;    // protege la zona donde se le dio la orden

    public Order next() {
        Order[] v = values();
        return v[(ordinal() + 1) % v.length];
    }
}
