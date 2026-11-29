package com.legionmod.thelegion.client;

import com.legionmod.thelegion.ModEntities;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import com.legionmod.thelegion.TheLegion;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = TheLegion.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.LEGIONNAIRE.get(), LegionnaireRenderer::new);
        event.registerEntityRenderer(ModEntities.BUILDER.get(), VillagerRenderer::new);
    }
}
