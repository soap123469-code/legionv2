package com.legionmod.thelegion.item;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;

public final class ItemKinds {
    private ItemKinds() { }

    /** Arma cuerpo a cuerpo de cualquier mod: cualquier objeto con daño de ataque en la mano principal (sin herramientas, armaduras ni arcos). */
    public static boolean isMeleeWeapon(ItemStack stack) {
        Item item = stack.getItem();
        if (item instanceof PickaxeItem || item instanceof ShovelItem || item instanceof HoeItem
                || item instanceof ArmorItem || item instanceof BowItem || item instanceof CrossbowItem) {
            return false;
        }
        return stack.getAttributeModifiers(EquipmentSlot.MAINHAND).containsKey(Attributes.ATTACK_DAMAGE);
    }

    /** Lo que sirve para reclutar a un aldeano: una espada/arma o un arco. */
    public static boolean isRecruitItem(ItemStack stack) {
        return stack.getItem() instanceof BowItem || isMeleeWeapon(stack);
    }
}
