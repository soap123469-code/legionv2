package com.legionmod.thelegion.builder;

import com.legionmod.thelegion.entity.BuilderEntity;
import com.legionmod.thelegion.village.FortressBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Lo que pasa cuando eliges una obra en el menu del constructor. */
public final class BuildService {
    private BuildService() { }

    public static void handle(ServerPlayer player, int entityId, int ordinal) {
        BuildOption[] all = BuildOption.values();
        if (ordinal < 0 || ordinal >= all.length) return;
        Entity e = player.level().getEntity(entityId);
        if (!(e instanceof BuilderEntity builder) || player.distanceToSqr(builder) > 144.0D) return;
        BuildOption opt = all[ordinal];

        HitResult hit = player.pick(32.0D, 1.0F, false);
        if (hit.getType() != HitResult.Type.BLOCK) {
            player.displayClientMessage(Component.translatable("msg.thelegion.builder_no_target"), true);
            return;
        }
        BlockPos origin = ((BlockHitResult) hit).getBlockPos().above();
        if (BuildQueue.size() > 8000) {
            player.displayClientMessage(Component.translatable("msg.thelegion.builder_busy"), true);
            return;
        }

        if (!player.getAbilities().instabuild) {
            List<Cost> missing = Materials.missing(player, opt.costs);
            if (!missing.isEmpty()) {
                MutableComponent list = Component.empty();
                for (int i = 0; i < missing.size(); i++) {
                    Cost c = missing.get(i);
                    if (i > 0) list.append(Component.literal(", "));
                    list.append(Component.literal(c.amount() + " x ")).append(
                            Component.translatable("material.thelegion." + c.material().key));
                }
                player.displayClientMessage(Component.translatable("msg.thelegion.builder_missing", list), false);
                return;
            }
            Materials.take(player, opt.costs);
        }

        ServerLevel level = player.serverLevel();
        Direction facing = player.getDirection();
        switch (opt.category) {
            case HOUSE -> HouseBuilder.build(level, origin, facing.getOpposite(), opt);
            case TERRAIN -> TerrainPrep.run(level, origin);
            case WALL -> WallBuilder.build(level, origin, facing, opt == BuildOption.WALL_LOW ? 0
                    : (opt == BuildOption.WALL_MEDIUM ? 1 : 2));
            case GATE -> GateBuilder.build(level, origin, facing);
            case FORTRESS -> FortressBuilder.buildFriendly(level, origin);
        }

        builder.getLookControl().setLookAt(Vec3.atCenterOf(origin));
        builder.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        player.displayClientMessage(Component.translatable("msg.thelegion.builder_started"), true);
    }
}
