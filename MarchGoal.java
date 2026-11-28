package com.legionmod.thelegion.invasion;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Los invasores marchan hacia el objetivo mientras no tengan a quien atacar. */
public class MarchGoal extends Goal {
    private final Mob mob;
    private final BlockPos target;
    private int timer;

    public MarchGoal(Mob mob, BlockPos target) {
        this.mob = mob;
        this.target = target;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return mob.getTarget() == null && mob.distanceToSqr(Vec3.atCenterOf(target)) > 100.0D;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void start() { timer = 0; }

    @Override
    public void tick() {
        if (--timer > 0) return;
        timer = 20;
        mob.getNavigation().moveTo(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D, 1.0D);
    }
}
