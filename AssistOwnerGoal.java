package com.legionmod.thelegion.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

/** Ataca lo mismo que esta atacando su dueño. */
public class AssistOwnerGoal extends TargetGoal {
    private final LegionnaireEntity soldier;
    private LivingEntity victim;
    private int timestamp;

    public AssistOwnerGoal(LegionnaireEntity soldier) {
        super(soldier, false);
        this.soldier = soldier;
        this.setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        Player owner = soldier.getOwner();
        if (owner == null) return false;
        victim = owner.getLastHurtMob();
        int t = owner.getLastHurtMobTimestamp();
        return t != timestamp && victim != null && soldier.canAttack(victim)
                && this.canAttack(victim, TargetingConditions.DEFAULT);
    }

    @Override
    public void start() {
        soldier.setTarget(victim);
        Player owner = soldier.getOwner();
        if (owner != null) timestamp = owner.getLastHurtMobTimestamp();
        super.start();
    }
}
