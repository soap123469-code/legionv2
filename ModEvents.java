package com.legionmod.thelegion;

import com.legionmod.thelegion.entity.LegionnaireEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = TheLegion.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModEvents {
    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.LEGIONNAIRE.get(), LegionnaireEntity.createAttributes().build());
        event.put(ModEntities.BUILDER.get(), Villager.createAttributes().build());
    }
}
