package com.legionmod.thelegion.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

/** Ataca a quien haya herido a su dueño. */
public class DefendOwnerGoal extends TargetGoal {
    private final LegionnaireEntity soldier;
    private LivingEntity attacker;
    private int timestamp;

    public DefendOwnerGoal(LegionnaireEntity soldier) {
        super(soldier, false);
        this.soldier = soldier;
        this.setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        Player owner = soldier.getOwner();
        if (owner == null) return false;
        attacker = owner.getLastHurtByMob();
        int t = owner.getLastHurtByMobTimestamp();
        return t != timestamp && attacker != null && soldier.canAttack(attacker)
                && this.canAttack(attacker, TargetingConditions.DEFAULT);
    }

    @Override
    public void start() {
        soldier.setTarget(attacker);
        Player owner = soldier.getOwner();
        if (owner != null) timestamp = owner.getLastHurtByMobTimestamp();
        super.start();
    }
}
