package com.legionmod.thelegion.builder;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Lectura del terreno: altura del suelo ignorando arboles y plantas, y que cuenta como "obstaculo" o "natural". */
public final class Terrain {
    private Terrain() { }

    /** Altura de pie sobre el suelo (primer bloque libre), sin contar troncos, hojas ni plantas. */
    public static int top(ServerLevel level, int x, int z) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
        while (y > level.getMinBuildHeight() + 1) {
            BlockState s = level.getBlockState(new BlockPos(x, y, z));
            boolean plant = !s.isAir() && s.canBeReplaced() && s.getFluidState().isEmpty();
            if (s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES) || plant) y--;
            else break;
        }
        return y + 1;
    }

    /** Arboles, hojas, flores, hierba alta, nieve fina... */
    public static boolean isObstacle(BlockState s) {
        if (s.isAir()) return false;
        return s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS)
                || (s.canBeReplaced() && s.getFluidState().isEmpty());
    }

    /** Bloques del terreno natural (los unicos que se cortan al nivelar). */
    public static boolean isNatural(BlockState s) {
        return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD)
                || s.is(Blocks.GRAVEL) || s.is(BlockTags.TERRACOTTA) || s.is(Blocks.SANDSTONE);
    }

    public static boolean solidGround(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return s.isFaceSturdy(level, pos, net.minecraft.core.Direction.UP) && level.getFluidState(pos).isEmpty();
    }
}
