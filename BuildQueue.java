package com.legionmod.thelegion.builder;

import com.legionmod.thelegion.LegionConfig;
import com.legionmod.thelegion.TheLegion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.Deque;

/** Los bloques de las obras se colocan poco a poco, para que se vea construir y no haya tirones. */
@Mod.EventBusSubscriber(modid = TheLegion.MODID)
public class BuildQueue {
    private static final Deque<Runnable> QUEUE = new ArrayDeque<>();
    private static int counter;

    public static int size() {
        return QUEUE.size();
    }

    public static void add(Runnable r) {
        QUEUE.add(r);
    }

    public static void set(ServerLevel level, BlockPos pos, BlockState state, int flags) {
        QUEUE.add(() -> {
            if (!level.hasChunkAt(pos)) return;
            level.setBlock(pos, state, flags);
            if (++counter % 4 == 0) {
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5D, pos.getY() + 1.0D,
                        pos.getZ() + 0.5D, 1, 0.3D, 0.2D, 0.3D, 0.0D);
            }
        });
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.level.isClientSide || QUEUE.isEmpty()) return;
        if (event.level.dimension() != Level.OVERWORLD) return;       // las obras de otras dimensiones tambien avanzan aqui
        int budget = LegionConfig.BUILDER_BLOCKS_PER_TICK.get();
        while (budget-- > 0 && !QUEUE.isEmpty()) QUEUE.poll().run();
    }
}
