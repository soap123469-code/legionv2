package com.legionmod.thelegion.village;

import com.legionmod.thelegion.LegionConfig;
import com.legionmod.thelegion.TheLegion;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

/**
 * Conecta las zonas separadas de las aldeas (por agua, barrancos o desniveles) con caminos, escaleras de 1 bloque
 * y puentes con barandas y farolillos. Analiza cada aldea una sola vez y construye de a poco para no dar tirones.
 *
 * Idea: se busca la salida de cada puerta, se agrupan las zonas por las que se puede caminar y, si hay mas de una
 * zona con casas, se tiende una ruta entre los puntos mas cercanos de cada par.
 */
@Mod.EventBusSubscriber(modid = TheLegion.MODID)
public class VillageImprover {
    private static final List<ResourceKey<Structure>> VILLAGES = List.of(
            BuiltinStructures.VILLAGE_PLAINS, BuiltinStructures.VILLAGE_DESERT, BuiltinStructures.VILLAGE_SAVANNA,
            BuiltinStructures.VILLAGE_SNOWY, BuiltinStructures.VILLAGE_TAIGA);
    private static final int MAX_ROUTE_CELLS = 90;
    private static final Deque<Placement> QUEUE = new ArrayDeque<>();

    private record Placement(BlockPos pos, BlockState state) { }
    private record Seed(int x, int z) { }

    private enum Style {
        PLAINS(Blocks.OAK_PLANKS, Blocks.OAK_FENCE, Blocks.OAK_LOG, Blocks.COBBLESTONE),
        DESERT(Blocks.CUT_SANDSTONE, Blocks.SANDSTONE_WALL, Blocks.SANDSTONE, Blocks.SANDSTONE),
        SAVANNA(Blocks.ACACIA_PLANKS, Blocks.ACACIA_FENCE, Blocks.ACACIA_LOG, Blocks.COBBLESTONE),
        TAIGA(Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_FENCE, Blocks.SPRUCE_LOG, Blocks.COBBLESTONE),
        SNOWY(Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_FENCE, Blocks.SPRUCE_LOG, Blocks.COBBLESTONE);

        final BlockState deck, fence, pillar, fill;

        Style(Block deck, Block fence, Block pillar, Block fill) {
            this.deck = deck.defaultBlockState();
            this.fence = fence.defaultBlockState();
            this.pillar = pillar.defaultBlockState();
            this.fill = fill.defaultBlockState();
        }

        static Style of(String name) {
            if (name.contains("desert")) return DESERT;
            if (name.contains("savanna")) return SAVANNA;
            if (name.contains("taiga")) return TAIGA;
            if (name.contains("snowy")) return SNOWY;
            return PLAINS;
        }
    }

    // ---------------- Eventos ----------------
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side.isClient()) return;
        if (!LegionConfig.VILLAGE_IMPROVE.get()) return;
        if (!(event.player instanceof ServerPlayer player) || player.tickCount % 200 != 0) return;
        ServerLevel level = player.serverLevel();
        if (level.dimension() != Level.OVERWORLD || QUEUE.size() > 1500) return;
        scan(level, player.blockPosition(), false);
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.level.isClientSide || QUEUE.isEmpty()) return;
        if (event.level.dimension() != Level.OVERWORLD) return;
        ServerLevel level = (ServerLevel) event.level;
        int budget = LegionConfig.PLACEMENTS_PER_TICK.get();
        while (budget-- > 0 && !QUEUE.isEmpty()) {
            Placement p = QUEUE.poll();
            if (!level.hasChunkAt(p.pos())) continue;      // chunk descargado: se omite
            level.setBlock(p.pos(), p.state(), 3);
        }
    }

    /** /legion improve (operadores): mejora la aldea cercana aunque ya se haya hecho, para probar. */
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("legion")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("improve").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    int routes = scan(p.serverLevel(), p.blockPosition(), true);
                    ctx.getSource().sendSuccess(() -> Component.translatable(
                            routes < 0 ? "msg.thelegion.village_none" : "msg.thelegion.village_found", routes), false);
                    return routes < 0 ? 0 : 1;
                })));
    }

    // ---------------- Busqueda ----------------
    /** Devuelve -1 si no hay aldea cerca, o la cantidad de rutas que se tendieron. */
    private static int scan(ServerLevel level, BlockPos center, boolean force) {
        LegionWorldData data = LegionWorldData.get(level.getServer());
        StructureManager sm = level.structureManager();
        Registry<Structure> reg = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (int dx = -64; dx <= 64; dx += 16) {
            for (int dz = -64; dz <= 64; dz += 16) {
                int x = center.getX() + dx;
                int z = center.getZ() + dz;
                if (!level.hasChunkAt(new BlockPos(x, 64, z))) continue;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 2;
                BlockPos p = new BlockPos(x, y, z);
                for (ResourceKey<Structure> key : VILLAGES) {
                    Structure structure = reg.get(key);
                    if (structure == null) continue;
                    StructureStart start = sm.getStructureAt(p, structure);
                    if (start == null || !start.isValid()) continue;
                    long id = start.getChunkPos().toLong();
                    if (!force && data.improved.contains(id)) continue;
                    BoundingBox bb = start.getBoundingBox();
                    if (!level.hasChunksAt(new BlockPos(bb.minX() - 12, 0, bb.minZ() - 12),
                            new BlockPos(bb.maxX() + 12, 0, bb.maxZ() + 12))) continue;
                    data.improved.add(id);
                    data.setDirty();
                    return plan(level, start, key.location().getPath());
                }
            }
        }
        return -1;
    }

    // ---------------- Analisis ----------------
    private static boolean walkable(ServerLevel level, int x, int y, int z) {
        BlockPos below = new BlockPos(x, y - 1, z);
        BlockState bs = level.getBlockState(below);
        if (!bs.isFaceSturdy(level, below, Direction.UP) || !level.getFluidState(below).isEmpty()
                || bs.is(BlockTags.LEAVES)) return false;
        BlockPos a = new BlockPos(x, y, z);
        BlockPos b = a.above();
        return level.getBlockState(a).getCollisionShape(level, a).isEmpty()
                && level.getBlockState(b).getCollisionShape(level, b).isEmpty();
    }

    private static int plan(ServerLevel level, StructureStart start, String styleName) {
        Style style = Style.of(styleName);
        BoundingBox bb = start.getBoundingBox();
        int x0 = bb.minX() - 8;
        int z0 = bb.minZ() - 8;
        int w = bb.maxX() - bb.minX() + 17;
        int d = bb.maxZ() - bb.minZ() + 17;
        if (w <= 0 || d <= 0 || w * d > 30000) return 0;

        // edificios (obstaculos) y salidas de puertas
        List<BoundingBox> buildings = new ArrayList<>();
        List<Seed> seeds = new ArrayList<>();
        for (StructurePiece piece : start.getPieces()) {
            BoundingBox pb = piece.getBoundingBox();
            if (pb.getYSpan() >= 4) buildings.add(pb);
            for (int x = pb.minX(); x <= pb.maxX(); x++) {
                for (int y = pb.minY(); y <= pb.maxY(); y++) {
                    for (int z = pb.minZ(); z <= pb.maxZ(); z++) {
                        BlockPos bp = new BlockPos(x, y, z);
                        BlockState st = level.getBlockState(bp);
                        if (st.getBlock() instanceof DoorBlock && st.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER) {
                            Direction f = st.getValue(DoorBlock.FACING);
                            BlockPos a = bp.relative(f);
                            BlockPos b = bp.relative(f.getOpposite());
                            BlockPos out = !pb.isInside(a) ? a : (!pb.isInside(b) ? b : null);
                            if (out != null) seeds.add(new Seed(out.getX(), out.getZ()));
                        }
                    }
                }
            }
        }
        if (seeds.size() < 2) return 0;

        // mapa de alturas y celdas por las que se puede caminar
        int[] h = new int[w * d];
        boolean[] walk = new boolean[w * d];
        for (int i = 0; i < w; i++) {
            for (int j = 0; j < d; j++) {
                int x = x0 + i;
                int z = z0 + j;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                h[i * d + j] = y;
                walk[i * d + j] = walkable(level, x, y, z);
            }
        }

        // zonas conectadas (BFS) a partir de las puertas
        int[] comp = new int[w * d];
        Arrays.fill(comp, -1);
        List<List<Integer>> cells = new ArrayList<>();
        List<Integer> doorCount = new ArrayList<>();
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (Seed s : seeds) {
            int si = s.x() - x0;
            int sj = s.z() - z0;
            int idx = -1;
            for (int k = -1; k < 4 && idx < 0; k++) {
                int ii = si + (k < 0 ? 0 : dirs[k][0]);
                int jj = sj + (k < 0 ? 0 : dirs[k][1]);
                if (ii < 0 || jj < 0 || ii >= w || jj >= d) continue;
                if (walk[ii * d + jj]) idx = ii * d + jj;
            }
            if (idx < 0) continue;
            if (comp[idx] >= 0) { doorCount.set(comp[idx], doorCount.get(comp[idx]) + 1); continue; }
            int id = cells.size();
            List<Integer> list = new ArrayList<>();
            Deque<Integer> queue = new ArrayDeque<>();
            queue.add(idx);
            comp[idx] = id;
            while (!queue.isEmpty()) {
                int cur = queue.poll();
                list.add(cur);
                int ci = cur / d;
                int cj = cur % d;
                for (int[] dir : dirs) {
                    int ni = ci + dir[0];
                    int nj = cj + dir[1];
                    if (ni < 0 || nj < 0 || ni >= w || nj >= d) continue;
                    int n = ni * d + nj;
                    if (walk[n] && comp[n] < 0 && Math.abs(h[n] - h[cur]) <= 1) {
                        comp[n] = id;
                        queue.add(n);
                    }
                }
            }
            cells.add(list);
            doorCount.add(1);
        }
        if (cells.size() < 2) return 0;

        int main = 0;
        for (int c = 1; c < cells.size(); c++) if (doorCount.get(c) > doorCount.get(main)) main = c;

        int routes = 0;
        for (int c = 0; c < cells.size() && routes < 6; c++) {
            if (c == main) continue;
            List<Integer> a = cells.get(c);
            List<Integer> b = cells.get(main);
            int stepA = Math.max(1, a.size() / 300);
            int stepB = Math.max(1, b.size() / 300);
            long best = Long.MAX_VALUE;
            int bestA = -1;
            int bestB = -1;
            for (int ia = 0; ia < a.size(); ia += stepA) {
                int ca = a.get(ia);
                for (int ib = 0; ib < b.size(); ib += stepB) {
                    int cb = b.get(ib);
                    long dxx = (ca / d) - (cb / d);
                    long dzz = (ca % d) - (cb % d);
                    long dist = dxx * dxx + dzz * dzz;
                    if (dist < best) { best = dist; bestA = ca; bestB = cb; }
                }
            }
            if (bestA < 0) continue;
            if (route(level, style, buildings,
                    x0 + bestA / d, z0 + bestA % d, h[bestA],
                    x0 + bestB / d, z0 + bestB % d, h[bestB])) routes++;
        }
        return routes;
    }

    // ---------------- Rutas ----------------
    private static boolean blocked(List<BoundingBox> buildings, int x, int z, int px, int pz) {
        for (BoundingBox b : buildings) {
            for (int k = 0; k < 2; k++) {
                int cx = x + px * k;
                int cz = z + pz * k;
                if (cx >= b.minX() && cx <= b.maxX() && cz >= b.minZ() && cz <= b.maxZ()) return true;
            }
        }
        return false;
    }

    /** Celdas {x, z, 1 si avanza por x / 0 si avanza por z}: primero un eje y luego el otro. */
    private static List<int[]> lShape(int ax, int az, int bx, int bz, boolean xFirst) {
        List<int[]> cells = new ArrayList<>();
        int x = ax;
        int z = az;
        if (xFirst) {
            int sx = Integer.compare(bx, ax);
            while (x != bx) { cells.add(new int[]{x, z, 1}); x += sx; }
            int sz = Integer.compare(bz, az);
            while (z != bz) { cells.add(new int[]{x, z, 0}); z += sz; }
        } else {
            int sz = Integer.compare(bz, az);
            while (z != bz) { cells.add(new int[]{x, z, 0}); z += sz; }
            int sx = Integer.compare(bx, ax);
            while (x != bx) { cells.add(new int[]{x, z, 1}); x += sx; }
        }
        cells.add(new int[]{bx, bz, xFirst ? 0 : 1});
        return cells;
    }

    private static boolean route(ServerLevel level, Style style, List<BoundingBox> buildings,
                                 int ax, int az, int ay, int bx, int bz, int by) {
        List<int[]> cells = null;
        for (boolean xFirst : new boolean[]{true, false}) {
            List<int[]> cand = lShape(ax, az, bx, bz, xFirst);
            if (cand.size() < 2 || cand.size() > MAX_ROUTE_CELLS) continue;
            boolean ok = true;
            for (int[] c : cand) {
                boolean axisX = c[2] == 1;
                if (blocked(buildings, c[0], c[1], axisX ? 0 : 1, axisX ? 1 : 0)) { ok = false; break; }
            }
            if (ok) { cells = cand; break; }
        }
        if (cells == null) return false;
        int n = cells.size();
        if (Math.abs(by - ay) > n - 1) return false;           // demasiado empinado

        // alturas: siguen el terreno si se puede caminar, y si no, una rampa de 1 bloque por celda
        int[] floor = new int[n];
        floor[0] = ay;
        for (int i = 1; i < n; i++) {
            int[] c = cells.get(i);
            int g = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c[0], c[1]);
            int desired = (int) Math.round(ay + (by - ay) * (i / (double) (n - 1)));
            int target = walkable(level, c[0], g, c[1]) ? g : desired;
            floor[i] = floor[i - 1] + Mth.clamp(target - floor[i - 1], -1, 1);
        }
        floor[n - 1] = by;
        for (int pass = 0; pass < 2; pass++) {
            for (int i = n - 2; i >= 0; i--) floor[i] = Mth.clamp(floor[i], floor[i + 1] - 1, floor[i + 1] + 1);
            for (int i = 1; i < n; i++) floor[i] = Mth.clamp(floor[i], floor[i - 1] - 1, floor[i - 1] + 1);
        }

        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState dirtPath = Blocks.DIRT_PATH.defaultBlockState();
        for (int i = 0; i < n; i++) {
            int[] c = cells.get(i);
            int y = floor[i];
            boolean axisX = c[2] == 1;
            int px = axisX ? 0 : 1;
            int pz = axisX ? 1 : 0;
            boolean gap = false;

            for (int wd = 0; wd < 2; wd++) {
                int x = c[0] + px * wd;
                int z = c[1] + pz * wd;
                BlockPos floorPos = new BlockPos(x, y - 1, z);
                for (int k = 1; k <= 3; k++) {                     // despeja 3 bloques de altura
                    BlockPos up = floorPos.above(k);
                    if (!level.getBlockState(up).isAir()) QUEUE.add(new Placement(up, air));
                }
                BlockState cur = level.getBlockState(floorPos);
                boolean solid = cur.isFaceSturdy(level, floorPos, Direction.UP)
                        && level.getFluidState(floorPos).isEmpty() && !cur.is(BlockTags.LEAVES);
                if (solid) {
                    if (cur.is(BlockTags.DIRT)) QUEUE.add(new Placement(floorPos, dirtPath));
                } else {
                    gap = true;
                    QUEUE.add(new Placement(floorPos, style.deck));
                    int depth = 0;
                    while (depth < 30) {                           // hasta cuanto hay hueco debajo
                        BlockPos q = floorPos.below(depth + 1);
                        BlockState qs = level.getBlockState(q);
                        if (qs.isFaceSturdy(level, q, Direction.UP) && level.getFluidState(q).isEmpty()) break;
                        depth++;
                    }
                    if (depth <= 3) {
                        for (int k = 1; k <= depth; k++) QUEUE.add(new Placement(floorPos.below(k), style.fill));
                    } else if (wd == 0 && i % 6 == 0) {
                        for (int k = 1; k <= depth; k++) QUEUE.add(new Placement(floorPos.below(k), style.pillar));
                    }
                }
            }

            // barandas en los puentes y un farolillo cada 8 celdas
            BlockPos outer1 = new BlockPos(c[0] - px, y, c[1] - pz);
            BlockPos outer2 = new BlockPos(c[0] + 2 * px, y, c[1] + 2 * pz);
            if (gap) {
                for (BlockPos o : new BlockPos[]{outer1, outer2}) {
                    BlockState os = level.getBlockState(o);
                    if (os.isAir() || !level.getFluidState(o).isEmpty()) QUEUE.add(new Placement(o, style.fence));
                }
            }
            if (i % 8 == 4) {
                BlockState os = level.getBlockState(outer2);
                if (gap || os.isAir()) {
                    if (!gap) QUEUE.add(new Placement(outer2, style.fence));
                    QUEUE.add(new Placement(outer2.above(), Blocks.LANTERN.defaultBlockState()));
                }
            }
        }
        return true;
    }
}
