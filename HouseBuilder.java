package com.legionmod.thelegion.builder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Casas de madera con cimientos de piedra, ventanas de cristal, puerta, cama y luz. La puerta mira a "toward". */
final class HouseBuilder {
    private HouseBuilder() { }

    static void build(ServerLevel level, BlockPos origin, Direction toward, BuildOption opt) {
        int w, d, floors;
        switch (opt) {
            case HOUSE_SMALL -> { w = 5; d = 5; floors = 1; }
            case HOUSE_MEDIUM -> { w = 7; d = 7; floors = 1; }
            default -> { w = 9; d = 9; floors = 2; }
        }
        int hw = w / 2;
        int hd = d / 2;
        Site s = new Site(level, origin, toward);

        // nivel de pie: el punto mas alto del terreno bajo la casa
        int y0 = Integer.MIN_VALUE;
        for (int dx = -hw; dx <= hw; dx++) {
            for (int dz = -hd; dz <= hd; dz++) {
                BlockPos p = s.xz(dx, dz);
                y0 = Math.max(y0, s.ground(p.getX(), p.getZ()));
            }
        }

        BlockState planks = Blocks.OAK_PLANKS.defaultBlockState();
        BlockState log = Blocks.OAK_LOG.defaultBlockState();
        BlockState cobble = Blocks.COBBLESTONE.defaultBlockState();
        BlockState pane = Blocks.GLASS_PANE.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        // 1) despejar y cimientos con piso
        s.clear(-hw - 1, -hd - 1, hw + 1, hd + 1, y0, y0 + floors * 4 + 2);
        for (int dx = -hw; dx <= hw; dx++) {
            for (int dz = -hd; dz <= hd; dz++) {
                BlockPos p = s.xz(dx, dz);
                boolean edge = Math.abs(dx) == hw || Math.abs(dz) == hd;
                s.foundation(p.getX(), p.getZ(), y0 - 2, cobble);
                s.put(new BlockPos(p.getX(), y0 - 1, p.getZ()), edge ? cobble : planks);
            }
        }

        // 2) paredes, ventanas y entrepisos/techo
        for (int f = 0; f < floors; f++) {
            int yBase = y0 + f * 4;
            for (int dx = -hw; dx <= hw; dx++) {
                for (int dz = -hd; dz <= hd; dz++) {
                    BlockPos p = s.xz(dx, dz);
                    boolean edge = Math.abs(dx) == hw || Math.abs(dz) == hd;
                    if (edge) {
                        boolean corner = Math.abs(dx) == hw && Math.abs(dz) == hd;
                        for (int h = 0; h < 3; h++) {
                            boolean door = f == 0 && dz == hd && dx == 0 && h <= 1;
                            if (door) continue;
                            boolean window = !corner && h == 1 && isWindow(dx, dz, hw, hd);
                            s.put(new BlockPos(p.getX(), yBase + h, p.getZ()), corner ? log : (window ? pane : planks));
                        }
                    }
                    boolean ladderHole = floors == 2 && f == 0 && dx == 0 && dz == -hd + 1;
                    if (!ladderHole) s.put(new BlockPos(p.getX(), yBase + 3, p.getZ()), planks);
                }
            }
        }

        // alero del techo
        int roofY = y0 + floors * 4 - 1;
        for (int dx = -hw - 1; dx <= hw + 1; dx++) {
            for (int dz = -hd - 1; dz <= hd + 1; dz++) {
                if (Math.abs(dx) != hw + 1 && Math.abs(dz) != hd + 1) continue;
                BlockPos p = s.xz(dx, dz);
                s.put(new BlockPos(p.getX(), roofY, p.getZ()), Blocks.OAK_SLAB.defaultBlockState());
            }
        }

        // 3) puerta
        Direction doorFacing = s.face(Direction.NORTH);
        BlockState lower = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, doorFacing)
                .setValue(DoorBlock.HINGE, DoorHingeSide.LEFT).setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
        BlockPos dp = s.xz(0, hd);
        s.put(new BlockPos(dp.getX(), y0, dp.getZ()), lower);
        s.put(new BlockPos(dp.getX(), y0 + 1, dp.getZ()), lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));

        // 4) interior: cama, mesa de trabajo, cofre, farol y (casa grande) escalera
        BlockState bed = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, s.face(Direction.NORTH));
        BlockPos foot = s.xz(-hw + 1, -hd + 2);
        BlockPos head = s.xz(-hw + 1, -hd + 1);
        s.put(new BlockPos(foot.getX(), y0, foot.getZ()), bed.setValue(BedBlock.PART, BedPart.FOOT), 2);
        s.put(new BlockPos(head.getX(), y0, head.getZ()), bed.setValue(BedBlock.PART, BedPart.HEAD), 2);
        BlockPos table = s.xz(hw - 1, -hd + 1);
        s.put(new BlockPos(table.getX(), y0, table.getZ()), Blocks.CRAFTING_TABLE.defaultBlockState());
        if (opt != BuildOption.HOUSE_SMALL) {
            BlockPos chest = s.xz(hw - 1, -hd + 2);
            s.put(new BlockPos(chest.getX(), y0, chest.getZ()),
                    Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, s.face(Direction.SOUTH)));
        }
        BlockPos mid = s.xz(0, 0);
        s.put(new BlockPos(mid.getX(), y0 + 2, mid.getZ()),
                Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        if (floors == 2) {
            BlockPos lp = s.xz(0, -hd + 1);
            BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, s.face(Direction.SOUTH));
            for (int y = y0; y <= y0 + 4; y++) s.put(new BlockPos(lp.getX(), y, lp.getZ()), ladder);
            BlockPos up = s.xz(0, 0);
            s.put(new BlockPos(up.getX(), y0 + 6, up.getZ()),
                    Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }

        // 5) farolillo junto a la puerta
        BlockPos post = s.xz(1, hd + 1);
        s.put(new BlockPos(post.getX(), y0, post.getZ()), Blocks.OAK_FENCE.defaultBlockState());
        s.put(new BlockPos(post.getX(), y0 + 1, post.getZ()), Blocks.LANTERN.defaultBlockState());
    }

    private static boolean isWindow(int dx, int dz, int hw, int hd) {
        return (Math.abs(dx) == hw && dz % 3 == 0)
                || (dz == -hd && dx % 3 == 0)
                || (dz == hd && Math.abs(dx) == 2);
    }
}
