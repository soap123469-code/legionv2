package com.legionmod.thelegion.builder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * Portal de piedra con puertas dobles de hierro. Las puertas de hierro solo se abren con redstone: hay una placa de presion
 * de piedra a cada lado de cada hoja, asi que se abren solas cuando alguien se acerca (por fuera o por dentro).
 * El portal queda suelto para que lo unas a tus muros.
 */
final class GateBuilder {
    private GateBuilder() { }

    static void build(ServerLevel level, BlockPos origin, Direction facing) {
        Direction run = facing.getClockWise();
        BlockState stone = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        // nivel: el mas alto de las celdas y sus accesos
        int base = Integer.MIN_VALUE;
        for (int off = -2; off <= 1; off++) {
            for (int t = -1; t <= 1; t++) {
                BlockPos c = origin.relative(run, off).relative(facing, t);
                base = Math.max(base, Terrain.top(level, c.getX(), c.getZ()));
            }
        }

        // despejar el paso y los accesos
        for (int off = -3; off <= 2; off++) {
            for (int t = -2; t <= 2; t++) {
                BlockPos c = origin.relative(run, off).relative(facing, t);
                for (int y = base; y <= base + 6; y++) {
                    BlockPos q = new BlockPos(c.getX(), y, c.getZ());
                    if (Terrain.isObstacle(level.getBlockState(q))) BuildQueue.set(level, q, air, 3);
                }
            }
        }

        for (int off = -2; off <= 1; off++) {
            BlockPos c = origin.relative(run, off);
            // suelo y cimientos
            for (int t = -1; t <= 1; t++) {
                BlockPos f = c.relative(facing, t);
                for (int y = base - 1; y > base - 13; y--) {
                    BlockPos q = new BlockPos(f.getX(), y, f.getZ());
                    if (y < base - 1 && Terrain.solidGround(level, q)) break;
                    BuildQueue.set(level, q, stone, 3);
                }
            }
            boolean pillar = off == -2 || off == 1;
            if (pillar) {
                for (int y = base; y <= base + 4; y++) BuildQueue.set(level, new BlockPos(c.getX(), y, c.getZ()), stone, 3);
                BuildQueue.set(level, new BlockPos(c.getX(), base + 5, c.getZ()), Blocks.LANTERN.defaultBlockState(), 3);
            } else {
                for (int y = base + 2; y <= base + 4; y++) BuildQueue.set(level, new BlockPos(c.getX(), y, c.getZ()), stone, 3);
                BlockState lower = Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, facing)
                        .setValue(DoorBlock.HINGE, off == -1 ? DoorHingeSide.LEFT : DoorHingeSide.RIGHT)
                        .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
                BuildQueue.set(level, new BlockPos(c.getX(), base, c.getZ()), lower, 3);
                BuildQueue.set(level, new BlockPos(c.getX(), base + 1, c.getZ()),
                        lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 3);
                // placas de presion a cada lado de la hoja (junto a ella)
                for (int side : new int[]{-1, 1}) {
                    BlockPos plate = c.relative(facing, side);
                    BuildQueue.set(level, new BlockPos(plate.getX(), base, plate.getZ()),
                            Blocks.STONE_PRESSURE_PLATE.defaultBlockState(), 3);
                }
            }
        }
    }
}
