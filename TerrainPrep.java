package com.legionmod.thelegion.builder;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Deja un terreno apto para una aldea: quita arboles y plantas, nivela (corta o rellena hasta 4 bloques),
 * agrega escalones hacia el terreno natural en las cuatro direcciones y farolillos en el borde.
 */
final class TerrainPrep {
    private static final int R = 11;

    private TerrainPrep() { }

    static void run(ServerLevel level, BlockPos origin) {
        int ox = origin.getX();
        int oz = origin.getZ();
        BlockState air = Blocks.AIR.defaultBlockState();

        // altura objetivo = mediana del terreno del circulo
        List<Integer> heights = new ArrayList<>();
        for (int dx = -R; dx <= R; dx++) {
            for (int dz = -R; dz <= R; dz++) {
                if (dx * dx + dz * dz <= R * R) heights.add(Terrain.top(level, ox + dx, oz + dz));
            }
        }
        Collections.sort(heights);
        int h = heights.get(heights.size() / 2);

        for (int dx = -R; dx <= R; dx++) {
            for (int dz = -R; dz <= R; dz++) {
                if (dx * dx + dz * dz > R * R) continue;
                int x = ox + dx;
                int z = oz + dz;
                int top = Terrain.top(level, x, z);
                if (!level.getFluidState(new BlockPos(x, top - 1, z)).isEmpty()) continue;     // no se tocan lagos

                // 1) obstaculos
                for (int y = top - 8; y <= top + 6; y++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (Terrain.isObstacle(level.getBlockState(p))) BuildQueue.set(level, p, air, 3);
                }

                // 2) nivelar
                int diff = top - h;
                BlockState surface = level.getBlockState(new BlockPos(x, top - 1, z));
                BlockState topBlock = surface.is(BlockTags.DIRT) ? Blocks.GRASS_BLOCK.defaultBlockState() : surface;
                if (diff > 0 && diff <= 4) {
                    for (int y = h; y <= top - 1; y++) {
                        BlockPos p = new BlockPos(x, y, z);
                        if (Terrain.isNatural(level.getBlockState(p))) BuildQueue.set(level, p, air, 3);
                    }
                    BuildQueue.set(level, new BlockPos(x, h - 1, z), topBlock, 3);
                } else if (diff < 0 && diff >= -4) {
                    for (int y = top; y <= h - 2; y++) {
                        BuildQueue.set(level, new BlockPos(x, y, z), Blocks.DIRT.defaultBlockState(), 3);
                    }
                    BuildQueue.set(level, new BlockPos(x, h - 1, z), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
                }
            }
        }

        // 3) escalones en las cuatro direcciones, hasta enlazar con el terreno natural
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : dirs) {
            int floor = h;
            for (int i = 1; i <= 10; i++) {
                int x = ox + d[0] * (R + i);
                int z = oz + d[1] * (R + i);
                int g = Terrain.top(level, x, z);
                floor = floor + Mth.clamp(g - floor, -1, 1);
                for (int w = 0; w < 2; w++) {
                    int px = x + (d[0] == 0 ? w : 0);
                    int pz = z + (d[1] == 0 ? w : 0);
                    for (int y = floor; y <= floor + 2; y++) {
                        BlockPos q = new BlockPos(px, y, pz);
                        if (Terrain.isObstacle(level.getBlockState(q))) BuildQueue.set(level, q, air, 3);
                    }
                    if (floor != g) BuildQueue.set(level, new BlockPos(px, floor - 1, pz), Blocks.COBBLESTONE.defaultBlockState(), 3);
                }
                if (floor == g) break;
            }
        }

        // 4) farolillos en el borde
        for (int k = 0; k < 8; k++) {
            double ang = k * Math.PI / 4.0D;
            int x = ox + (int) Math.round(Math.cos(ang) * (R - 1));
            int z = oz + (int) Math.round(Math.sin(ang) * (R - 1));
            BuildQueue.set(level, new BlockPos(x, h, z), Blocks.OAK_FENCE.defaultBlockState(), 3);
            BuildQueue.set(level, new BlockPos(x, h + 1, z), Blocks.LANTERN.defaultBlockState(), 3);
        }
    }
}
