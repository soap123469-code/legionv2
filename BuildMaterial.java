package com.legionmod.thelegion.builder;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.Tags;

/** Materiales que pide el constructor (se aceptan los de cualquier mod que usen las etiquetas normales). */
public enum BuildMaterial {
    PLANKS("planks"),
    LOGS("logs"),
    STONE("stone"),
    GLASS("glass"),
    IRON("iron"),
    REDSTONE("redstone");

    public final String key;

    BuildMaterial(String key) {
        this.key = key;
    }

    public boolean matches(ItemStack s) {
        switch (this) {
            case PLANKS: return s.is(ItemTags.PLANKS);
            case LOGS: return s.is(ItemTags.LOGS);
            case STONE: return s.is(ItemTags.STONE_CRAFTING_MATERIALS) || s.is(Tags.Items.COBBLESTONE)
                    || s.is(Items.STONE) || s.is(Items.STONE_BRICKS);
            case GLASS: return s.is(Tags.Items.GLASS_PANES);
            case IRON: return s.is(Tags.Items.INGOTS_IRON);
            default: return s.is(Tags.Items.DUSTS_REDSTONE);
        }
    }
}
