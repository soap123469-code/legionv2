package com.legionmod.thelegion.builder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Plano local de una obra. Las coordenadas locales (dx, dz) tienen +z hacia "toward" (por ejemplo, hacia el jugador, para que
 * la puerta de una casa mire a quien la pidio). La altura de la obra la fija cada constructor.
 */
final class Site {
    final ServerLevel level;
    final BlockPos origin;
    final int rot;
    final RandomSource rnd;

    Site(ServerLevel level, BlockPos origin, Direction toward) {
        this.level = level;
        this.origin = origin;
        this.rnd = level.random;
        int r = 0;
        Direction d = Direction.SOUTH;
        while (d != toward && r < 4) {
            d = d.getClockWise();
            r++;
        }
        this.rot = r % 4;
    }

    /** Local -> mundo (solo x y z; la y la pone quien llama). */
    BlockPos xz(int dx, int dz) {
        int x, z;
        if (rot == 1) { x = -dz; z = dx; }
        else if (rot == 2) { x = -dx; z = -dz; }
        else if (rot == 3) { x = dz; z = -dx; }
        else { x = dx; z = dz; }
        return new BlockPos(origin.getX() + x, 0, origin.getZ() + z);
    }

    Direction face(Direction local) {
        Direction d = local;
        for (int i = 0; i < rot; i++) d = d.getClockWise();
        return d;
    }

    int ground(int x, int z) {
        return Terrain.top(level, x, z);
    }

    void put(BlockPos pos, BlockState st) {
        BuildQueue.set(level, pos, st, 3);
    }

    void put(BlockPos pos, BlockState st, int flags) {
        BuildQueue.set(level, pos, st, flags);
    }

    /** Rellena hacia abajo desde fromY hasta tocar suelo firme (maximo 12 bloques). */
    void foundation(int x, int z, int fromY, BlockState fill) {
        for (int y = fromY; y > fromY - 12; y--) {
            BlockPos q = new BlockPos(x, y, z);
            if (Terrain.solidGround(level, q)) break;
            put(q, fill);
        }
    }

    /** Quita arboles y plantas de un recuadro (sin tocar construcciones ya hechas). */
    void clear(int x0, int z0, int x1, int z1, int yFrom, int yTo) {
        for (int dx = x0; dx <= x1; dx++) {
            for (int dz = z0; dz <= z1; dz++) {
                BlockPos p = xz(dx, dz);
                for (int y = yFrom; y <= yTo; y++) {
                    BlockPos q = new BlockPos(p.getX(), y, p.getZ());
                    if (Terrain.isObstacle(level.getBlockState(q))) {
                        put(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
    }
}
