package com.legionmod.thelegion;

import net.minecraftforge.common.ForgeConfigSpec;

public class LegionConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue VILLAGE_IMPROVE;
    public static final ForgeConfigSpec.IntValue PLACEMENTS_PER_TICK;
    public static final ForgeConfigSpec.BooleanValue FORTRESS_ENABLED;
    public static final ForgeConfigSpec.IntValue FORTRESS_GARRISON;
    public static final ForgeConfigSpec.BooleanValue INVASIONS_ENABLED;
    public static final ForgeConfigSpec.IntValue INVASION_MIN_MINUTES;
    public static final ForgeConfigSpec.IntValue INVASION_MAX_MINUTES;
    public static final ForgeConfigSpec.DoubleValue INVASION_SCALE;
    public static final ForgeConfigSpec.IntValue INVASION_WAVES;
    public static final ForgeConfigSpec.IntValue INVASION_MIN_SOLDIERS;
    public static final ForgeConfigSpec.IntValue BUILDER_BLOCKS_PER_TICK;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        VILLAGE_IMPROVE = b.comment("Conecta las zonas separadas de las aldeas con caminos, escaleras y puentes.")
                .define("villageImprovement", true);
        PLACEMENTS_PER_TICK = b.comment("Bloques que se colocan por tick al construir (menos = menos tirones).")
                .defineInRange("placementsPerTick", 150, 10, 2000);
        FORTRESS_ENABLED = b.comment("Rodea con una fortaleza cada puesto de saqueadores (pillagers) que encuentres.")
                .define("fortressEnabled", true);
        FORTRESS_GARRISON = b.comment("Saqueadores de la guarnicion de cada fortaleza (ademas, 1/3 de vindicators, 1/8 de evokers y 1/14 de ravagers). 0 = sin guarnicion.")
                .defineInRange("fortressGarrison", 14, 0, 60);
        INVASIONS_ENABLED = b.comment("Invasiones por oleadas contra los jugadores que tengan soldados.")
                .define("invasionsEnabled", true);
        INVASION_MIN_MINUTES = b.comment("Minutos minimos entre una invasion y otra.")
                .defineInRange("invasionMinMinutes", 30, 1, 600);
        INVASION_MAX_MINUTES = b.comment("Minutos maximos entre una invasion y otra.")
                .defineInRange("invasionMaxMinutes", 45, 1, 600);
        INVASION_SCALE = b.comment("Multiplicador del tamaño de las oleadas (1.0 = normal). Ademas crece con tu ejercito (+10% por soldado, hasta +200%).")
                .defineInRange("invasionScale", 1.0D, 0.1D, 5.0D);
        INVASION_WAVES = b.comment("Cantidad de oleadas por invasion.")
                .defineInRange("invasionWaves", 5, 1, 12);
        INVASION_MIN_SOLDIERS = b.comment("Soldados propios (a menos de 80 bloques) que hacen falta para que te invadan. 0 = siempre.")
                .defineInRange("invasionMinSoldiers", 1, 0, 100);
        BUILDER_BLOCKS_PER_TICK = b.comment("Bloques que coloca el constructor por tick (menos = se ve construir mas lento).")
                .defineInRange("builderBlocksPerTick", 10, 1, 400);
        SPEC = b.build();
    }
}
