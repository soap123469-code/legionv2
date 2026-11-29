package com.legionmod.thelegion.entity;

import com.legionmod.thelegion.network.ModNetwork;
import com.legionmod.thelegion.network.OpenBuilderMenuPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.PacketDistributor;

/**
 * El Constructor: un aldeano normal (con su nariz y todo) con el traje de albañil. En vez del comercio, al hacerle clic derecho
 * abre el menu de obras: casas, preparar terreno, muros, puertas con redstone y fortalezas.
 */
public class BuilderEntity extends Villager {
    public BuilderEntity(EntityType<? extends Villager> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    /** Siempre con el traje de albañil, aunque no tenga puesto de trabajo. */
    @Override
    public VillagerData getVillagerData() {
        return super.getVillagerData().setProfession(VillagerProfession.MASON);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!this.level().isClientSide && player instanceof ServerPlayer sp) {
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new OpenBuilderMenuPacket(this.getId()));
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }
}
