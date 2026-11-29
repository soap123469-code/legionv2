package com.legionmod.thelegion.network;

import com.legionmod.thelegion.client.BuilderClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: abre el menu del constructor. */
public class OpenBuilderMenuPacket {
    private final int entityId;

    public OpenBuilderMenuPacket(int entityId) {
        this.entityId = entityId;
    }

    public static void encode(OpenBuilderMenuPacket p, FriendlyByteBuf buf) {
        buf.writeInt(p.entityId);
    }

    public static OpenBuilderMenuPacket decode(FriendlyByteBuf buf) {
        return new OpenBuilderMenuPacket(buf.readInt());
    }

    public static void handle(OpenBuilderMenuPacket p, Supplier<NetworkEvent.Context> sup) {
        NetworkEvent.Context ctx = sup.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> BuilderClient.open(p.entityId)));
        ctx.setPacketHandled(true);
    }
}
