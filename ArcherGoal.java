package com.legionmod.thelegion.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** El arquero mantiene la distancia y dispara flechas al objetivo. */
public class ArcherGoal extends Goal {
    private final LegionnaireEntity soldier;
    private int cooldown;

    public ArcherGoal(LegionnaireEntity soldier) {
        this.soldier = soldier;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity t = soldier.getTarget();
        return soldier.usesBow() && t != null && t.isAlive();
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void start() { cooldown = 10; }

    @Override
    public void stop() { soldier.getNavigation().stop(); }

    @Override
    public void tick() {
        LivingEntity t = soldier.getTarget();
        if (t == null) return;
        double d = soldier.distanceTo(t);
        boolean sees = soldier.hasLineOfSight(t);
        soldier.getLookControl().setLookAt(t, 30F, 30F);

        if (d < 6.0D) {                                   // demasiado cerca: retrocede
            Vec3 away = soldier.position().subtract(t.position()).normalize();
            soldier.getNavigation().moveTo(soldier.getX() + away.x * 4.0D, soldier.getY(),
                    soldier.getZ() + away.z * 4.0D, 1.1D);
        } else if (d > 18.0D || !sees) {                  // lejos o sin vista: se acerca
            soldier.getNavigation().moveTo(t, 1.0D);
        } else {
            soldier.getNavigation().stop();
        }

        if (--cooldown <= 0 && d <= 20.0D && sees) {
            soldier.shootArrow(t);
            cooldown = 30;
        }
    }
}
