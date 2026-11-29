package com.legionmod.thelegion.client;

import net.minecraft.client.Minecraft;

/** Clase solo-cliente: nunca se carga en servidores dedicados. */
public class BuilderClient {
    public static void open(int entityId) {
        Minecraft.getInstance().setScreen(new BuilderScreen(entityId));
    }
}
