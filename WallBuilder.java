package com.legionmod.thelegion.builder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Tramo de muro de 24 bloques que se extiende de lado a lado frente a ti. Bajo: 3 de alto, delgado. Medio: 5 de alto,
 * 2 de grosor, con pasarela y escaleras. Alto: 8 de alto, 3 de grosor, con pasarela, almenas y escaleras en los extremos.
 * El muro sigue la altura del terreno y se cimenta hasta el suelo firme.
 */
final class WallBuilder {
    private static final int HALF = 12;

    private WallBuilder() { }

    static void build(ServerLevel level, BlockPos origin, Direction facing, int tier) {
        Direction run = facing.getClockWise();
        Direction inner = facing.getOpposite();           // lado del jugador
        int height = tier == 0 ? 3 : (tier == 1 ? 5 : 8);
        int thick = tier == 0 ? 1 : (tier == 1 ? 2 : 3);
        RandomSource rnd = level.random;
        BlockState planks = Blocks.DARK_OAK_PLANKS.defaultBlockState();

        // sacar arboles y plantas del recorrido
        for (int i = -HALF; i < HALF; i++) {
            for (int t = 0; t < thick; t++) {
                BlockPos col = origin.relative(run, i).relative(facing, t);
                int g = Terrain.top(level, col.getX(), col.getZ());
                for (int y = g; y <= g + height + 1; y++) {
                    BlockPos q = new BlockPos(col.getX(), y, col.getZ());
                    if (Terrain.isObstacle(level.getBlockState(q))) {
                        BuildQueue.set(level, q, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        }

        for (int i = -HALF; i < HALF; i++) {
            for (int t = 0; t < thick; t++) {
                BlockPos col = origin.relative(run, i).relative(facing, t);
                int g = Terrain.top(level, col.getX(), col.getZ());
                for (int y = g - 1; y > g - 13; y--) {                       // cimientos
                    BlockPos q = new BlockPos(col.getX(), y, col.getZ());
                    if (Terrain.solidGround(level, q)) break;
                    BuildQueue.set(level, q, Blocks.STONE_BRICKS.defaultBlockState(), 3);
                }
                for (int y = g - 1; y <= g + height - 2; y++) {              // cuerpo
                    BuildQueue.set(level, new BlockPos(col.getX(), y, col.getZ()), brick(rnd), 3);
                }
                int topY = g + height - 1;
                boolean outer = t == thick - 1;
                if (tier == 0) {
                    BuildQueue.set(level, new BlockPos(col.getX(), topY, col.getZ()), brick(rnd), 3);
                } else {
                    // pasarela de madera y almenas en el borde exterior
                    BuildQueue.set(level, new BlockPos(col.getX(), topY, col.getZ()), outer ? brick(rnd) : planks, 3);
                    if (outer && i % 2 == 0) {
                        BuildQueue.set(level, new BlockPos(col.getX(), topY + 1, col.getZ()),
                                Blocks.STONE_BRICKS.defaultBlockState(), 3);
                    }
                }
            }
        }

        // escaleras de mano en los dos extremos, del lado del jugador
        if (tier >= 1) {
            for (int i : new int[]{-HALF, HALF - 1}) {
                BlockPos base = origin.relative(run, i);
                int g = Terrain.top(level, base.getX(), base.getZ());
                BlockPos lp = base.relative(inner);
                BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, inner);
                for (int y = g; y <= g + height - 1; y++) {
                    BuildQueue.set(level, new BlockPos(lp.getX(), y, lp.getZ()), ladder, 3);
                }
            }
        }
    }

    private static BlockState brick(RandomSource rnd) {
        int r = rnd.nextInt(10);
        return r == 0 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState()
                : r == 1 ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState()
                : Blocks.STONE_BRICKS.defaultBlockState();
    }
}
