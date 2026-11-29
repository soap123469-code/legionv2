package com.legionmod.thelegion.entity;

import com.legionmod.thelegion.TheLegion;
import com.legionmod.thelegion.item.ItemKinds;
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

/** Clic derecho a un aldeano con una espada (o cualquier arma) o un arco: se une a la Legion. */
@Mod.EventBusSubscriber(modid = TheLegion.MODID)
public class RecruitEvents {

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (event.getTarget() instanceof BuilderEntity) return;      // los constructores no se reclutan
        if (!(event.getTarget() instanceof Villager villager)) return;
        Player player = event.getEntity();
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (!ItemKinds.isRecruitItem(held)) return;

        // se cancela siempre para que no se abra la pantalla de comercio
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (player.level().isClientSide) return;

        if (villager.isBaby()) {
            player.displayClientMessage(Component.translatable("msg.thelegion.too_young"), true);
            return;
        }
        LegionnaireEntity soldier = LegionnaireEntity.recruit(villager, player, held);
        if (soldier == null) return;

        if (!player.getAbilities().instabuild) held.shrink(1);
        villager.discard();
        player.level().addFreshEntity(soldier);

        SoldierClass c = soldier.getSoldierClass();
        player.displayClientMessage(Component.translatable("msg.thelegion.recruited",
                Component.translatable("class.thelegion." + (c == null ? "knight" : c.name().toLowerCase()))), true);
        soldier.playSound(SoundEvents.VILLAGER_YES, 1.0F, 1.0F);
        soldier.playSound(SoundEvents.ARMOR_EQUIP_IRON, 1.0F, 1.0F);
        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, soldier.getX(), soldier.getY() + 1.0, soldier.getZ(),
                    12, 0.4, 0.6, 0.4, 0.05);
        }
    }
}
