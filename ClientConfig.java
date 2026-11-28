package com.legionmod.thelegion;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

public class ClientConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue USE_MCA_SKINS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> SKINS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        USE_MCA_SKINS = b.comment(
                        "Si Minecraft Comes Alive esta instalado, arma la skin de cada legionario combinando las capas de MCA",
                        "(piel, cara, ropa de guardia/arquero/armero/herrero de armas y pelo). No copia nada: lo hace en memoria.")
                .define("useMcaSkins", true);
        SKINS = b.comment(
                        "Skins de respaldo (si MCA no esta instalado o useMcaSkins = false). Formato modid:ruta/textura.png,",
                        "skin de jugador de 64x64 con brazos anchos. Las que no existan se ignoran.")
                .defineListAllowEmpty("skinTextures", List.of(
                        "thelegion:textures/entity/legionnaire_0.png",
                        "thelegion:textures/entity/legionnaire_1.png",
                        "thelegion:textures/entity/legionnaire_2.png",
                        "thelegion:textures/entity/legionnaire_3.png"), o -> o instanceof String);
        SPEC = b.build();
    }
}
