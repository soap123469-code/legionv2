package com.legionmod.thelegion.invasion;

import com.legionmod.thelegion.TheLegion;
import com.legionmod.thelegion.entity.LegionnaireEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.raid.Raider;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Los saqueadores (pillagers, vindicators, evokers, ravagers) tambien atacan a tus legionarios. */
@Mod.EventBusSubscriber(modid = TheLegion.MODID)
public class RaiderEvents {
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (event.getEntity() instanceof Raider raider) {
            raider.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(raider, LegionnaireEntity.class, true));
        }
    }
}
