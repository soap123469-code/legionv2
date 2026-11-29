package com.legionmod.thelegion.village;

import com.legionmod.thelegion.LegionConfig;
import com.legionmod.thelegion.TheLegion;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Rodea cada puesto de saqueadores (la torre unica) con una fortaleza: muralla con almenas, 4 torres en las esquinas,
 * puerta, patio con fogata, armeria con botin, barracas y una guarnicion de saqueadores. La torre original queda en el centro.
 * Se construye de a poco. Cada puesto se fortifica una sola vez.
 */
@Mod.EventBusSubscriber(modid = TheLegion.MODID)
public class FortressBuilder {
    private static final Deque<Runnable> QUEUE = new ArrayDeque<>();
    private static final int R = 14;     // la muralla va de -R a +R alrededor del centro
    private static final ResourceLocation LOOT = new ResourceLocation("minecraft", "chests/pillager_outpost");

    // ---------------- Eventos ----------------
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side.isClient()) return;
        if (!LegionConfig.FORTRESS_ENABLED.get()) return;
        if (!(event.player instanceof ServerPlayer player) || player.tickCount % 200 != 100) return;
        ServerLevel level = player.serverLevel();
        if (level.dimension() != Level.OVERWORLD || QUEUE.size() > 3000) return;
        scan(level, player.blockPosition(), false);
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.level.isClientSide || QUEUE.isEmpty()) return;
        if (event.level.dimension() != Level.OVERWORLD) return;
        int budget = LegionConfig.PLACEMENTS_PER_TICK.get();
        while (budget-- > 0 && !QUEUE.isEmpty()) QUEUE.poll().run();
    }

    /** /legion fortress (operadores): fortifica el puesto cercano o, si no hay, construye una fortaleza delante de ti. */
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("legion")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("fortress").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    ServerLevel level = p.serverLevel();
                    if (!scan(level, p.blockPosition(), true)) {
                        BlockPos spot = p.blockPosition().relative(p.getDirection(), R + 12);
                        int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spot.getX(), spot.getZ());
                        build(level, new BlockPos(spot.getX(), h, spot.getZ()), null);
                    }
                    ctx.getSource().sendSuccess(() -> Component.translatable("msg.thelegion.fortress_built"), false);
                    return 1;
                })));
    }

    // ---------------- Busqueda de puestos ----------------
    private static boolean scan(ServerLevel level, BlockPos center, boolean force) {
        LegionWorldData data = LegionWorldData.get(level.getServer());
        StructureManager sm = level.structureManager();
        Registry<Structure> reg = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Structure outpost = reg.get(BuiltinStructures.PILLAGER_OUTPOST);
        if (outpost == null) return false;
        for (int dx = -64; dx <= 64; dx += 16) {
            for (int dz = -64; dz <= 64; dz += 16) {
                int x = center.getX() + dx;
                int z = center.getZ() + dz;
                if (!level.hasChunkAt(new BlockPos(x, 64, z))) continue;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 2;
                StructureStart start = sm.getStructureAt(new BlockPos(x, y, z), outpost);
                if (start == null || !start.isValid()) continue;
                long id = start.getChunkPos().toLong();
                if (!force && data.fortified.contains(id)) continue;
                BoundingBox bb = start.getBoundingBox();
                if (!level.hasChunksAt(new BlockPos(bb.minX() - 24, 0, bb.minZ() - 24),
                        new BlockPos(bb.maxX() + 24, 0, bb.maxZ() + 24))) continue;
                data.fortified.add(id);
                data.setDirty();
                BlockPos c = bb.getCenter();
                build(level, new BlockPos(c.getX(), 0, c.getZ()), bb);
                for (ServerPlayer p : level.players()) {
                    if (p.distanceToSqr(c.getX(), p.getY(), c.getZ()) < 160.0D * 160.0D) {
                        p.displayClientMessage(Component.translatable("msg.thelegion.fortress_spotted"), true);
                    }
                }
                return true;
            }
        }
        return false;
    }

    static void build(ServerLevel level, BlockPos center, @Nullable BoundingBox keep) {
        new Plan(level, center, keep, level.random.nextInt(4), true).run();
    }

    /** Fortaleza para el jugador (la pide al constructor): sin guarnicion de saqueadores y con cofres vacios. */
    public static void buildFriendly(ServerLevel level, BlockPos center) {
        new Plan(level, new BlockPos(center.getX(), 0, center.getZ()), null, level.random.nextInt(4), false).run();
    }

    // ---------------- Plano de la fortaleza ----------------
    private static class Plan {
        final ServerLevel level;
        final BlockPos c;
        final BoundingBox keep;
        final int rot;
        final RandomSource rnd;
        final boolean hostile;
        final List<BlockPos> towerSpots = new ArrayList<>();

        Plan(ServerLevel level, BlockPos c, @Nullable BoundingBox keep, int rot, boolean hostile) {
            this.hostile = hostile;
            this.level = level;
            this.c = c;
            this.keep = keep;
            this.rot = rot;
            this.rnd = level.random;
        }

        /** Coordenadas locales (dx, dz) -> mundo, con rotacion. */
        BlockPos at(int dx, int dz) {
            int x, z;
            if (rot == 1) { x = -dz; z = dx; }
            else if (rot == 2) { x = -dx; z = -dz; }
            else if (rot == 3) { x = dz; z = -dx; }
            else { x = dx; z = dz; }
            return new BlockPos(c.getX() + x, 0, c.getZ() + z);
        }

        Direction rotate(Direction d) {
            for (int i = 0; i < rot; i++) d = d.getClockWise();
            return d;
        }

        int ground(int x, int z) {
            return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        }

        boolean solidGround(BlockPos q) {
            BlockState s = level.getBlockState(q);
            return s.isFaceSturdy(level, q, Direction.UP) && level.getFluidState(q).isEmpty();
        }

        boolean inKeep(BlockPos w) {
            return keep != null && w.getX() >= keep.minX() - 2 && w.getX() <= keep.maxX() + 2
                    && w.getZ() >= keep.minZ() - 2 && w.getZ() <= keep.maxZ() + 2;
        }

        void put(BlockPos pos, BlockState st) {
            QUEUE.add(() -> {
                if (level.hasChunkAt(pos)) level.setBlock(pos, st, 2);
            });
        }

        BlockState wallState() {
            int r = rnd.nextInt(10);
            return r == 0 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState()
                    : r == 1 ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState()
                    : Blocks.STONE_BRICKS.defaultBlockState();
        }

        /** Rellena hacia abajo desde "fromY" hasta tocar suelo firme (maximo 12 bloques). */
        void foundation(int x, int z, int fromY) {
            for (int y = fromY; y > fromY - 12; y--) {
                BlockPos q = new BlockPos(x, y, z);
                if (solidGround(q)) break;
                put(q, Blocks.STONE_BRICKS.defaultBlockState());
            }
        }

        void run() {
            BlockState air = Blocks.AIR.defaultBlockState();

            // 1) despejar el patio: arboles, hojas y plantas (sin tocar la torre original)
            for (int dx = -R + 1; dx <= R - 1; dx++) {
                for (int dz = -R + 1; dz <= R - 1; dz++) {
                    BlockPos w = at(dx, dz);
                    if (inKeep(w)) continue;
                    int g = ground(w.getX(), w.getZ());
                    for (int dy = -8; dy <= 5; dy++) {
                        BlockPos p = new BlockPos(w.getX(), g + dy, w.getZ());
                        BlockState s = level.getBlockState(p);
                        if (!s.isAir() && (s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.canBeReplaced())) put(p, air);
                    }
                }
            }

            // 2) muralla con almenas y puerta (dz = +R, ancho 3)
            for (int dx = -R; dx <= R; dx++) {
                for (int dz = -R; dz <= R; dz++) {
                    if (Math.abs(dx) != R && Math.abs(dz) != R) continue;
                    BlockPos w = at(dx, dz);
                    int g = ground(w.getX(), w.getZ());
                    foundation(w.getX(), z(w), g - 1);
                    boolean gate = dz == R && Math.abs(dx) <= 1;
                    if (gate) {
                        put(new BlockPos(w.getX(), g - 1, w.getZ()), Blocks.STONE_BRICKS.defaultBlockState());
                        for (int dy = 0; dy <= 3; dy++) put(new BlockPos(w.getX(), g + dy, w.getZ()), air);
                        put(new BlockPos(w.getX(), g + 4, w.getZ()), Blocks.DARK_OAK_PLANKS.defaultBlockState());
                        put(new BlockPos(w.getX(), g + 5, w.getZ()), Blocks.DARK_OAK_SLAB.defaultBlockState());
                        continue;
                    }
                    for (int y = g - 1; y <= g + 4; y++) put(new BlockPos(w.getX(), y, w.getZ()), wallState());
                    if ((dx + dz) % 2 == 0) put(new BlockPos(w.getX(), g + 5, w.getZ()), Blocks.STONE_BRICKS.defaultBlockState());
                }
            }

            // 3) torres en las cuatro esquinas
            for (int sx : new int[]{-R, R}) {
                for (int sz : new int[]{-R, R}) tower(sx, sz);
            }

            // 4) armeria (botin) y barracas dentro del patio, cerca de la puerta
            hut(-9, 5, 5, 5, true);
            hut(5, 5, 5, 5, false);

            // 5) fogata y farolillos
            BlockPos camp = at(0, 9);
            put(new BlockPos(camp.getX(), ground(camp.getX(), camp.getZ()), camp.getZ()), Blocks.CAMPFIRE.defaultBlockState());
            for (int side : new int[]{-3, 3}) {
                BlockPos lp = at(side, R);
                int g = ground(lp.getX(), lp.getZ());
                put(new BlockPos(lp.getX(), g + 6, lp.getZ()), Blocks.LANTERN.defaultBlockState());
            }

            // 6) guarnicion (al final, cuando ya esta construido)
            if (hostile) QUEUE.add(this::spawnGarrison);
        }

        int z(BlockPos w) { return w.getZ(); }

        void tower(int sx, int sz) {
            int base = Integer.MIN_VALUE;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos w = at(sx + dx, sz + dz);
                    base = Math.max(base, ground(w.getX(), w.getZ()));
                }
            }
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos w = at(sx + dx, sz + dz);
                    foundation(w.getX(), w.getZ(), base - 1);
                    for (int y = base - 1; y <= base + 9; y++) put(new BlockPos(w.getX(), y, w.getZ()), wallState());
                    boolean rim = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                    if (rim && (dx + dz) % 2 == 0) {
                        put(new BlockPos(w.getX(), base + 10, w.getZ()), Blocks.STONE_BRICKS.defaultBlockState());
                    }
                }
            }
            BlockPos mid = at(sx, sz);
            put(new BlockPos(mid.getX(), base + 10, mid.getZ()),
                    Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
            BlockPos spot = at(sx + 1, sz);
            towerSpots.add(new BlockPos(spot.getX(), base + 10, spot.getZ()));
        }

        /** Cabana de 5x5 (la puerta mira al patio). La armeria lleva 2 cofres con botin de saqueadores. */
        void hut(int x0, int z0, int w, int d, boolean armory) {
            int base = Integer.MIN_VALUE;
            for (int dx : new int[]{0, w - 1}) {
                for (int dz : new int[]{0, d - 1}) {
                    BlockPos p = at(x0 + dx, z0 + dz);
                    base = Math.max(base, ground(p.getX(), p.getZ()));
                }
            }
            BlockState planks = Blocks.DARK_OAK_PLANKS.defaultBlockState();
            for (int dx = 0; dx < w; dx++) {
                for (int dz = 0; dz < d; dz++) {
                    BlockPos p = at(x0 + dx, z0 + dz);
                    foundation(p.getX(), p.getZ(), base - 2);
                    put(new BlockPos(p.getX(), base - 1, p.getZ()), planks);
                    boolean edge = dx == 0 || dz == 0 || dx == w - 1 || dz == d - 1;
                    for (int dy = 0; dy <= 2; dy++) {
                        boolean door = dz == 0 && dx == w / 2 && dy <= 1;
                        put(new BlockPos(p.getX(), base + dy, p.getZ()),
                                edge && !door ? planks : Blocks.AIR.defaultBlockState());
                    }
                    put(new BlockPos(p.getX(), base + 3, p.getZ()), planks);
                }
            }
            if (armory) {
                Direction facing = rotate(Direction.NORTH);
                for (int dx : new int[]{1, w - 2}) {
                    BlockPos chest = at(x0 + dx, z0 + d - 2);
                    BlockPos pos = new BlockPos(chest.getX(), base, chest.getZ());
                    put(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing));
                    if (hostile) QUEUE.add(() -> RandomizableContainerBlockEntity.setLootTable(level, rnd, pos, LOOT));
                }
            } else {
                for (int dx = 1; dx <= 2; dx++) {                 // literas sencillas
                    BlockPos b = at(x0 + dx, z0 + d - 2);
                    put(new BlockPos(b.getX(), base, b.getZ()), Blocks.RED_WOOL.defaultBlockState());
                }
            }
        }

        // ---------- Guarnicion ----------
        void spawnGarrison() {
            int n = LegionConfig.FORTRESS_GARRISON.get();
            if (n <= 0) return;
            List<EntityType<? extends Mob>> kinds = new ArrayList<>();
            for (int i = 0; i < n; i++) kinds.add(EntityType.PILLAGER);
            for (int i = 0; i < n / 3; i++) kinds.add(EntityType.VINDICATOR);
            for (int i = 0; i < n / 8; i++) kinds.add(EntityType.EVOKER);
            for (int i = 0; i < n / 14; i++) kinds.add(EntityType.RAVAGER);
            int tower = 0;
            for (int i = 0; i < kinds.size(); i++) {
                BlockPos pos;
                if (i < towerSpots.size() && kinds.get(i) == EntityType.PILLAGER) {
                    pos = towerSpots.get(tower++ % towerSpots.size());    // los primeros arqueros van en las torres
                } else {
                    BlockPos w = at(rnd.nextInt(2 * R - 7) - (R - 4), rnd.nextInt(R + 1) - (R - 3));
                    if (inKeep(w)) w = at(-3, -3);
                    pos = new BlockPos(w.getX(), ground(w.getX(), w.getZ()), w.getZ());
                }
                spawn(kinds.get(i), pos);
            }
        }

        void spawn(EntityType<? extends Mob> type, BlockPos pos) {
            if (!level.hasChunkAt(pos)) return;
            Mob mob = type.create(level);
            if (mob == null) return;
            mob.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, rnd.nextFloat() * 360.0F, 0.0F);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null, null);
            mob.setPersistenceRequired();
            mob.restrictTo(c, R + 4);                    // se quedan dentro de la fortaleza
            level.addFreshEntityWithPassengers(mob);
        }
    }
}
