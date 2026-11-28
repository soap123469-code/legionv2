package com.legionmod.thelegion.invasion;

import com.legionmod.thelegion.LegionConfig;
import com.legionmod.thelegion.TheLegion;
import com.legionmod.thelegion.entity.LegionnaireEntity;
import com.legionmod.thelegion.village.LegionWorldData;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Invasiones por oleadas: cada cierto tiempo, si tienes soldados, un ejercito de saqueadores marcha hacia donde estas.
 * Cada oleada es mayor que la anterior (y todas crecen con tu ejercito). Hay barra de jefe, recompensa al ganar
 * y un comando de prueba (/legion invasion).
 */
@Mod.EventBusSubscriber(modid = TheLegion.MODID)
public class InvasionManager {
    private static final Map<UUID, Invasion> ACTIVE = new HashMap<>();

    private static class Invasion {
        final UUID playerId;
        final BlockPos target;
        final int totalWaves;
        final double scale;
        int wave = 0;
        int countdown = 600;          // 30 s antes de la primera oleada
        int waveInitial = 0;
        int waveTicks = 0;
        int totalTicks = 0;
        int intermission = 0;
        final List<UUID> alive = new ArrayList<>();
        final ServerBossEvent bar = new ServerBossEvent(Component.translatable("bossbar.thelegion.invasion_incoming"),
                BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);

        Invasion(UUID playerId, BlockPos target, int totalWaves, double scale) {
            this.playerId = playerId;
            this.target = target;
            this.totalWaves = totalWaves;
            this.scale = scale;
        }
    }

    // ---------------- Eventos ----------------
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side.isClient()) return;
        if (!LegionConfig.INVASIONS_ENABLED.get()) return;
        if (!(event.player instanceof ServerPlayer player) || player.tickCount % 100 != 50) return;
        maybeStart(player);
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.level.isClientSide || ACTIVE.isEmpty()) return;
        if (event.level.dimension() != Level.OVERWORLD || event.level.getGameTime() % 20 != 0) return;
        ServerLevel level = (ServerLevel) event.level;
        for (Invasion inv : new ArrayList<>(ACTIVE.values())) tickInvasion(level, inv);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Invasion inv = ACTIVE.get(event.getEntity().getUUID());
        if (inv != null) {
            inv.bar.removeAllPlayers();
            ACTIVE.remove(inv.playerId);
        }
    }

    /** /legion invasion (operadores): empieza una invasion contra ti ahora mismo, para probar. */
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("legion")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("invasion").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    boolean ok = start(p, countSoldiers(p));
                    ctx.getSource().sendSuccess(() -> Component.translatable(
                            ok ? "msg.thelegion.invasion_warning" : "msg.thelegion.invasion_active"), false);
                    return ok ? 1 : 0;
                })));
    }

    // ---------------- Inicio ----------------
    private static int roll(ServerLevel level) {
        int lo = Math.min(LegionConfig.INVASION_MIN_MINUTES.get(), LegionConfig.INVASION_MAX_MINUTES.get());
        int hi = Math.max(LegionConfig.INVASION_MIN_MINUTES.get(), LegionConfig.INVASION_MAX_MINUTES.get());
        return (lo + level.random.nextInt(hi - lo + 1)) * 1200;
    }

    private static int countSoldiers(ServerPlayer player) {
        return player.serverLevel().getEntitiesOfClass(LegionnaireEntity.class,
                player.getBoundingBox().inflate(80.0D), s -> player.getUUID().equals(s.getOwnerUUID())).size();
    }

    private static void maybeStart(ServerPlayer player) {
        if (ACTIVE.containsKey(player.getUUID())) return;
        ServerLevel level = player.serverLevel();
        if (level.dimension() != Level.OVERWORLD) return;
        LegionWorldData data = LegionWorldData.get(level.getServer());
        long now = level.getGameTime();
        Long next = data.nextInvasion.get(player.getUUID());
        if (next == null) {                                   // primera vez: se programa la primera invasion
            data.nextInvasion.put(player.getUUID(), now + roll(level));
            data.setDirty();
            return;
        }
        if (now < next || player.getHealth() < 10.0F) return;
        int soldiers = countSoldiers(player);
        if (soldiers < LegionConfig.INVASION_MIN_SOLDIERS.get()) return;   // espera hasta que tengas soldados
        if (start(player, soldiers)) {
            data.nextInvasion.put(player.getUUID(), now + roll(level));
            data.setDirty();
        }
    }

    private static boolean start(ServerPlayer player, int soldiers) {
        if (ACTIVE.containsKey(player.getUUID())) return false;
        double scale = LegionConfig.INVASION_SCALE.get() * (1.0D + Math.min(soldiers, 20) * 0.1D);
        Invasion inv = new Invasion(player.getUUID(), player.blockPosition(), LegionConfig.INVASION_WAVES.get(), scale);
        inv.bar.addPlayer(player);
        ACTIVE.put(player.getUUID(), inv);
        player.displayClientMessage(Component.translatable("msg.thelegion.invasion_warning"), false);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 3.0F, 0.7F);
        return true;
    }

    // ---------------- Desarrollo ----------------
    private static void tickInvasion(ServerLevel level, Invasion inv) {
        ServerPlayer p = level.getServer().getPlayerList().getPlayer(inv.playerId);
        if (p == null || !p.isAlive() || p.level() != level
                || p.distanceToSqr(Vec3.atCenterOf(inv.target)) > 160.0D * 160.0D) {
            end(level, inv, false);
            return;
        }
        inv.totalTicks += 20;
        if (inv.totalTicks > 18000) { end(level, inv, false); return; }     // maximo 15 minutos

        if (inv.countdown > 0) {
            inv.countdown -= 20;
            if (inv.countdown <= 0) startWave(level, inv);
            return;
        }
        inv.alive.removeIf(id -> {
            Entity e = level.getEntity(id);
            return e == null || !e.isAlive();
        });
        inv.bar.setProgress(Mth.clamp(inv.waveInitial == 0 ? 0.0F : inv.alive.size() / (float) inv.waveInitial, 0.0F, 1.0F));
        inv.waveTicks += 20;

        boolean cleared = inv.alive.size() <= Math.max(1, inv.waveInitial / 5) || inv.waveTicks > 3600;
        if (!cleared) return;
        if (inv.wave >= inv.totalWaves) { end(level, inv, true); return; }
        if (inv.intermission <= 0) inv.intermission = 200;                  // 10 s de respiro
        inv.intermission -= 20;
        if (inv.intermission <= 0) startWave(level, inv);
    }

    private static int scaled(int base, double scale) {
        return Math.max(1, (int) Math.round(base * scale));
    }

    private static void startWave(ServerLevel level, Invasion inv) {
        inv.wave++;
        inv.waveTicks = 0;
        inv.intermission = 0;
        inv.alive.clear();
        int w = inv.wave;
        double angle = level.random.nextDouble() * Math.PI * 2.0D;      // los atacantes llegan desde una direccion

        spawnGroup(level, inv, EntityType.PILLAGER, scaled(4 + 2 * w, inv.scale), angle, false);
        spawnGroup(level, inv, EntityType.VINDICATOR, scaled(2 + w, inv.scale), angle, false);
        if (w >= 3) spawnGroup(level, inv, EntityType.EVOKER, scaled(w - 1, inv.scale), angle, false);
        if (w >= 4) spawnGroup(level, inv, EntityType.RAVAGER, scaled(w - 2, inv.scale), angle, false);
        if (w == inv.totalWaves) spawnGroup(level, inv, EntityType.VINDICATOR, 1, angle, true);   // capitan

        inv.waveInitial = inv.alive.size();
        inv.bar.setName(Component.translatable("bossbar.thelegion.invasion", inv.wave, inv.totalWaves));
        inv.bar.setProgress(1.0F);
        ServerPlayer p = level.getServer().getPlayerList().getPlayer(inv.playerId);
        if (p != null) {
            p.displayClientMessage(Component.translatable("msg.thelegion.invasion_wave", inv.wave, inv.totalWaves), true);
            level.playSound(null, p.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 3.0F, 0.8F);
        }
    }

    private static void spawnGroup(ServerLevel level, Invasion inv, EntityType<? extends Mob> type,
                                   int count, double angle, boolean captain) {
        double cx = inv.target.getX() + Math.cos(angle) * 46.0D;
        double cz = inv.target.getZ() + Math.sin(angle) * 46.0D;
        for (int i = 0; i < count; i++) {
            for (int attempt = 0; attempt < 6; attempt++) {
                int x = (int) Math.round(cx + (level.random.nextDouble() - 0.5D) * 16.0D);
                int z = (int) Math.round(cz + (level.random.nextDouble() - 0.5D) * 16.0D);
                if (!level.hasChunkAt(new BlockPos(x, 64, z))) continue;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                BlockPos pos = new BlockPos(x, y, z);
                if (!level.getFluidState(pos.below()).isEmpty()) continue;

                Mob mob = type.create(level);
                if (mob == null) return;
                mob.moveTo(x + 0.5D, y, z + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null);
                if (captain) {
                    mob.setCustomName(Component.translatable("entity.thelegion.captain"));
                    mob.setCustomNameVisible(true);
                    AttributeInstance hp = mob.getAttribute(Attributes.MAX_HEALTH);
                    if (hp != null) hp.setBaseValue(80.0D);
                    mob.setHealth(mob.getMaxHealth());
                }
                mob.goalSelector.addGoal(6, new MarchGoal(mob, inv.target));
                level.addFreshEntityWithPassengers(mob);
                inv.alive.add(mob.getUUID());
                break;
            }
        }
    }

    private static void end(ServerLevel level, Invasion inv, boolean victory) {
        inv.bar.removeAllPlayers();
        ACTIVE.remove(inv.playerId);
        ServerPlayer p = level.getServer().getPlayerList().getPlayer(inv.playerId);
        if (p == null) return;
        if (victory) {
            p.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 48000, 1));
            ItemStack reward = new ItemStack(Items.EMERALD, 10 + 4 * inv.totalWaves);
            if (!p.getInventory().add(reward)) p.drop(reward, false);
            p.giveExperiencePoints(150 + 50 * inv.totalWaves);
            p.displayClientMessage(Component.translatable("msg.thelegion.invasion_victory"), false);
        } else {
            p.displayClientMessage(Component.translatable("msg.thelegion.invasion_defeat"), false);
        }
    }
}
