package com.legionmod.thelegion.entity;

import com.legionmod.thelegion.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ToolActions;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.UUID;

/**
 * Legionario: soldado aliado con clase (caballero, arquero o lancero). Usa el equipo normal de Minecraft
 * (mano, mano secundaria y 4 piezas de armadura), asi que acepta armas y armaduras de cualquier mod
 * (diamante, netherita, Spartan Weaponry...). Su daño sale del arma que lleve.
 */
public class LegionnaireEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> ORDER =
            SynchedEntityData.defineId(LegionnaireEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CLASS =
            SynchedEntityData.defineId(LegionnaireEntity.class, EntityDataSerializers.INT);   // -1 = sin asignar
    private static final EntityDataAccessor<Integer> SKIN =
            SynchedEntityData.defineId(LegionnaireEntity.class, EntityDataSerializers.INT);

    @Nullable
    private UUID ownerUUID;
    private BlockPos guardPos = BlockPos.ZERO;

    public LegionnaireEntity(EntityType<? extends LegionnaireEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        for (EquipmentSlot slot : EquipmentSlot.values()) this.setGuaranteedDrop(slot);   // suelta todo su equipo al morir
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.ATTACK_DAMAGE, 2.0D)      // el arma suma su propio daño
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.1D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new ArcherGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2D, true) {
            @Override
            public boolean canUse() {
                LivingEntity t = LegionnaireEntity.this.getTarget();
                return t != null && !LegionnaireEntity.this.usesBow()
                        && LegionnaireEntity.this.allowedChase(t) && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                LivingEntity t = LegionnaireEntity.this.getTarget();
                return t != null && !LegionnaireEntity.this.usesBow()
                        && LegionnaireEntity.this.allowedChase(t) && super.canContinueToUse();
            }

            /** El lancero golpea desde mas lejos. */
            @Override
            protected double getAttackReachSqr(LivingEntity target) {
                double base = super.getAttackReachSqr(target);
                return LegionnaireEntity.this.getSoldierClass() == SoldierClass.SPEARMAN ? base + 4.5D : base;
            }
        });
        this.goalSelector.addGoal(3, new FollowOwnerGoal(this));
        this.goalSelector.addGoal(4, new GuardPostGoal(this));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new DefendOwnerGoal(this));
        this.targetSelector.addGoal(2, new AssistOwnerGoal(this));
        this.targetSelector.addGoal(3, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Monster.class, 10, true, false,
                e -> LegionnaireEntity.this.allowedChase(e)));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ORDER, Order.FOLLOW.ordinal());
        this.entityData.define(CLASS, -1);
        this.entityData.define(SKIN, 0);
    }

    // ---------- Datos ----------
    public Order getOrder() {
        Order[] v = Order.values();
        return v[Mth.clamp(this.entityData.get(ORDER), 0, v.length - 1)];
    }

    public void setOrder(Order order) {
        this.entityData.set(ORDER, order.ordinal());
        if (order == Order.GUARD) guardPos = blockPosition();
        this.getNavigation().stop();
    }

    @Nullable
    public SoldierClass getSoldierClass() {
        int c = this.entityData.get(CLASS);
        SoldierClass[] v = SoldierClass.values();
        return c < 0 || c >= v.length ? null : v[c];
    }

    public int getSkinSeed() { return this.entityData.get(SKIN); }

    public BlockPos getGuardPos() { return guardPos; }

    public void setOwner(Player player) { this.ownerUUID = player.getUUID(); }

    @Nullable
    public UUID getOwnerUUID() { return ownerUUID; }

    @Nullable
    public Player getOwner() {
        return ownerUUID == null ? null : this.level().getPlayerByUUID(ownerUUID);
    }

    /** Asigna la clase y ajusta vida, velocidad y equipo basico que le falte. */
    public void assignClass(SoldierClass c) {
        this.entityData.set(CLASS, c.ordinal());
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(c.health);
        this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(c.speed);
        this.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(c.knockbackResistance);
        this.setHealth(this.getMaxHealth());
        giveDefaultGear(c);
    }

    private void giveDefaultGear(SoldierClass c) {
        if (c == SoldierClass.ARCHER) {
            if (getMainHandItem().isEmpty()) setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        } else {
            if (getMainHandItem().isEmpty()) setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
            if (c == SoldierClass.KNIGHT && getOffhandItem().isEmpty()) {
                setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            }
        }
    }

    /** Convierte a un aldeano en soldado. La clase sale de lo que le des: arco = arquero; arma = caballero o lancero. */
    @Nullable
    public static LegionnaireEntity recruit(Villager villager, Player owner, ItemStack weapon) {
        LegionnaireEntity s = ModEntities.LEGIONNAIRE.get().create(villager.level());
        if (s == null) return null;
        s.moveTo(villager.getX(), villager.getY(), villager.getZ(), villager.getYRot(), 0F);
        SoldierClass c = weapon.getItem() instanceof BowItem ? SoldierClass.ARCHER
                : (villager.getRandom().nextBoolean() ? SoldierClass.KNIGHT : SoldierClass.SPEARMAN);
        ItemStack one = weapon.copy();
        one.setCount(1);
        s.setItemSlot(EquipmentSlot.MAINHAND, one);
        s.assignClass(c);
        s.entityData.set(SKIN, villager.getUUID().hashCode());   // el mismo aldeano conserva siempre su aspecto
        s.setOwner(owner);
        if (villager.hasCustomName()) s.setCustomName(villager.getCustomName());
        return s;
    }

    @Override
    public void tick() {
        super.tick();
        // legionarios sin clase (huevo de aparicion o /summon): se sortea una
        if (!this.level().isClientSide && this.entityData.get(CLASS) < 0) {
            SoldierClass[] v = SoldierClass.values();
            this.entityData.set(SKIN, this.getRandom().nextInt());
            assignClass(v[this.getRandom().nextInt(v.length)]);
        }
    }

    public boolean usesBow() {
        return getSoldierClass() == SoldierClass.ARCHER && getMainHandItem().getItem() instanceof BowItem;
    }

    public void shootArrow(LivingEntity target) {
        AbstractArrow arrow = ProjectileUtil.getMobArrow(this, new ItemStack(Items.ARROW), 1.0F);
        double dx = target.getX() - this.getX();
        double dy = target.getY(0.3333333333333333D) - arrow.getY();
        double dz = target.getZ() - this.getZ();
        double h = Math.sqrt(dx * dx + dz * dz);
        arrow.shoot(dx, dy + h * 0.2D, dz, 1.6F, 6.0F);
        this.playSound(SoundEvents.SKELETON_SHOOT, 1.0F, 1.0F / (this.getRandom().nextFloat() * 0.4F + 0.8F));
        this.swing(InteractionHand.MAIN_HAND);
        this.level().addFreshEntity(arrow);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Order", getOrder().ordinal());
        tag.putInt("Class", this.entityData.get(CLASS));
        tag.putInt("Skin", getSkinSeed());
        tag.putLong("GuardPos", guardPos.asLong());
        if (ownerUUID != null) tag.putUUID("Owner", ownerUUID);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(ORDER, tag.getInt("Order"));
        this.entityData.set(SKIN, tag.getInt("Skin"));
        int c = tag.contains("Class") ? tag.getInt("Class") : -1;
        SoldierClass[] v = SoldierClass.values();
        if (c >= 0 && c < v.length) {
            // restaura las estadisticas de la clase sin tocar el equipo que ya tenia
            this.entityData.set(CLASS, c);
            this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(v[c].health);
            this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(v[c].speed);
            this.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(v[c].knockbackResistance);
        }
        guardPos = BlockPos.of(tag.getLong("GuardPos"));
        if (tag.hasUUID("Owner")) ownerUUID = tag.getUUID("Owner");
    }

    // ---------- Reglas de combate segun la orden ----------
    /** FOLLOW: persigue cerca de su dueño. HOLD: solo a quien se acerca. GUARD: dentro de su zona. */
    boolean allowedChase(LivingEntity target) {
        switch (getOrder()) {
            case HOLD:
                return distanceToSqr(target) < (usesBow() ? 400.0D : 16.0D);
            case GUARD:
                return target.distanceToSqr(Vec3.atCenterOf(guardPos)) < 144.0D;
            default:
                Player owner = getOwner();
                return owner == null || owner.distanceToSqr(target) < 576.0D;
        }
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        if (ownerUUID != null && target.getUUID().equals(ownerUUID)) return false;
        if (target instanceof LegionnaireEntity other && ownerUUID != null && ownerUUID.equals(other.ownerUUID)) return false;
        return super.canAttack(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Entity e = source.getEntity();
        if (e != null && ownerUUID != null && e.getUUID().equals(ownerUUID)) return false;   // sin fuego amigo
        return super.hurt(source, amount);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.VILLAGER_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.VILLAGER_DEATH; }

    // ---------- Interaccion ----------
    private static EquipmentSlot slotFor(ItemStack s) {
        if (s.getItem() instanceof ArmorItem armor) return armor.getEquipmentSlot();
        if (s.canPerformAction(ToolActions.SHIELD_BLOCK)) return EquipmentSlot.OFFHAND;
        return EquipmentSlot.MAINHAND;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (this.level().isClientSide) return InteractionResult.SUCCESS;

        if (ownerUUID == null) ownerUUID = player.getUUID();                 // si no tiene dueño, lo adopta
        if (!player.getUUID().equals(ownerUUID)) {
            player.displayClientMessage(Component.translatable("msg.thelegion.not_yours"), true);
            return InteractionResult.CONSUME;
        }

        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) {
            if (player.isShiftKeyDown()) {                                    // agachado + mano vacia: cambia la orden
                setOrder(getOrder().next());
                player.displayClientMessage(Component.translatable("msg.thelegion.order."
                        + getOrder().name().toLowerCase()), true);
            } else {                                                          // mano vacia: estado
                SoldierClass c = getSoldierClass();
                player.displayClientMessage(Component.translatable("msg.thelegion.status",
                        Component.translatable("class.thelegion." + (c == null ? "knight" : c.name().toLowerCase())),
                        Component.translatable("order.thelegion." + getOrder().name().toLowerCase()),
                        (int) getHealth(), (int) getMaxHealth()), true);
            }
            return InteractionResult.CONSUME;
        }

        // con un objeto en la mano: lo equipa (arma, escudo o pieza de armadura de cualquier material) y te devuelve lo que llevaba
        EquipmentSlot slot = slotFor(held);
        ItemStack old = getItemBySlot(slot);
        ItemStack one = player.getAbilities().instabuild ? held.copy() : held.split(1);
        one.setCount(1);
        setItemSlot(slot, one);
        setGuaranteedDrop(slot);
        if (!old.isEmpty() && !player.getInventory().add(old)) player.drop(old, false);
        player.displayClientMessage(Component.translatable("msg.thelegion.equipped", one.getHoverName()), true);
        this.playSound(SoundEvents.ARMOR_EQUIP_IRON, 1.0F, 1.0F);
        return InteractionResult.CONSUME;
    }

    // ---------- Goals de movimiento ----------
    private static class FollowOwnerGoal extends Goal {
        private final LegionnaireEntity soldier;
        private Player owner;
        private int timer;

        FollowOwnerGoal(LegionnaireEntity soldier) {
            this.soldier = soldier;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (soldier.getOrder() != Order.FOLLOW) return false;
            owner = soldier.getOwner();
            return owner != null && soldier.distanceToSqr(owner) > 49.0D;
        }

        @Override
        public boolean canContinueToUse() {
            return soldier.getOrder() == Order.FOLLOW && owner != null && owner.isAlive()
                    && soldier.distanceToSqr(owner) > 12.0D;
        }

        @Override
        public void start() { timer = 0; }

        @Override
        public void stop() { soldier.getNavigation().stop(); owner = null; }

        @Override
        public void tick() {
            soldier.getLookControl().setLookAt(owner, 10F, soldier.getMaxHeadXRot());
            if (--timer > 0) return;
            timer = 10;
            if (soldier.distanceToSqr(owner) > 576.0D) {
                soldier.moveTo(owner.getX(), owner.getY(), owner.getZ(), soldier.getYRot(), soldier.getXRot());
                soldier.getNavigation().stop();
            } else {
                soldier.getNavigation().moveTo(owner, 1.1D);
            }
        }
    }

    private static class GuardPostGoal extends Goal {
        private final LegionnaireEntity soldier;
        private int timer;

        GuardPostGoal(LegionnaireEntity soldier) {
            this.soldier = soldier;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return soldier.getOrder() == Order.GUARD
                    && soldier.distanceToSqr(Vec3.atCenterOf(soldier.getGuardPos())) > 36.0D;
        }

        @Override
        public boolean canContinueToUse() {
            return soldier.getOrder() == Order.GUARD
                    && soldier.distanceToSqr(Vec3.atCenterOf(soldier.getGuardPos())) > 4.0D;
        }

        @Override
        public void start() { timer = 0; }

        @Override
        public void tick() {
            if (--timer > 0) return;
            timer = 10;
            BlockPos p = soldier.getGuardPos();
            soldier.getNavigation().moveTo(p.getX() + 0.5D, p.getY(), p.getZ() + 0.5D, 1.0D);
        }

        @Override
        public void stop() { soldier.getNavigation().stop(); }
    }
}
