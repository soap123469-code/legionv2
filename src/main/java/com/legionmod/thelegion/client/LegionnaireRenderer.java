package com.legionmod.thelegion.client;

import com.legionmod.thelegion.entity.LegionnaireEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;

/** Modelo de jugador (brazos anchos) con skin elegida de la lista y capa de armadura (vanilla y de otros mods). */
public class LegionnaireRenderer extends HumanoidMobRenderer<LegionnaireEntity, PlayerModel<LegionnaireEntity>> {
    public LegionnaireRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        this.addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                ctx.getModelManager()));
    }

    @Override
    public ResourceLocation getTextureLocation(LegionnaireEntity entity) {
        return SkinPool.get(entity);
    }
}
