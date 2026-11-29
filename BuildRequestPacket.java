package com.legionmod.thelegion.network;

import com.legionmod.thelegion.builder.BuildService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: el jugador eligio una obra en el menu. */
public class BuildRequestPacket {
    private final int entityId;
    private final int option;

    public BuildRequestPacket(int entityId, int option) {
        this.entityId = entityId;
        this.option = option;
    }

    public static void encode(BuildRequestPacket p, FriendlyByteBuf buf) {
        buf.writeInt(p.entityId);
        buf.writeInt(p.option);
    }

    public static BuildRequestPacket decode(FriendlyByteBuf buf) {
        return new BuildRequestPacket(buf.readInt(), buf.readInt());
    }

    public static void handle(BuildRequestPacket p, Supplier<NetworkEvent.Context> sup) {
        NetworkEvent.Context ctx = sup.get();
        ServerPlayer sender = ctx.getSender();
        ctx.enqueueWork(() -> {
            if (sender != null) BuildService.handle(sender, p.entityId, p.option);
        });
        ctx.setPacketHandled(true);
    }
}
