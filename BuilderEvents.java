package com.legionmod.thelegion.entity;

import com.legionmod.thelegion.ModEntities;
import com.legionmod.thelegion.ModItems;
import com.legionmod.thelegion.TheLegion;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Clic derecho a un aldeano con los Planos de Constructor: se vuelve constructor. */
@Mod.EventBusSubscriber(modid = TheLegion.MODID)
public class BuilderEvents {
    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getTarget() instanceof Villager villager) || villager instanceof BuilderEntity) return;
        Player player = event.getEntity();
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (!held.is(ModItems.BLUEPRINT.get())) return;

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (player.level().isClientSide) return;

        if (villager.isBaby()) {
            player.displayClientMessage(Component.translatable("msg.thelegion.too_young"), true);
            return;
        }
        BuilderEntity builder = ModEntities.BUILDER.get().create(player.level());
        if (builder == null) return;
        builder.moveTo(villager.getX(), villager.getY(), villager.getZ(), villager.getYRot(), 0F);
        if (villager.hasCustomName()) builder.setCustomName(villager.getCustomName());
        villager.discard();
        player.level().addFreshEntity(builder);

        if (!player.getAbilities().instabuild) held.shrink(1);
        player.displayClientMessage(Component.translatable("msg.thelegion.builder_ready"), true);
        builder.playSound(SoundEvents.VILLAGER_YES, 1.0F, 1.0F);
        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, builder.getX(), builder.getY() + 1.0, builder.getZ(),
                    12, 0.4, 0.6, 0.4, 0.05);
        }
    }
}
