package com.legionmod.thelegion.network;

import com.legionmod.thelegion.TheLegion;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModNetwork {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(TheLegion.MODID, "main"),
            () -> VERSION, VERSION::equals, VERSION::equals);

    public static void register() {
        CHANNEL.registerMessage(0, OpenBuilderMenuPacket.class,
                OpenBuilderMenuPacket::encode, OpenBuilderMenuPacket::decode, OpenBuilderMenuPacket::handle);
        CHANNEL.registerMessage(1, BuildRequestPacket.class,
                BuildRequestPacket::encode, BuildRequestPacket::decode, BuildRequestPacket::handle);
    }
}
