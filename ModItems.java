package com.legionmod.thelegion;

import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, TheLegion.MODID);

    /** Para pruebas: aparece un legionario sin dueño (la clase se sortea). Lo normal es reclutar aldeanos. */
    public static final RegistryObject<Item> LEGIONNAIRE_SPAWN_EGG = ITEMS.register("legionnaire_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.LEGIONNAIRE, 0xAA1E1E, 0xD6AA3C, new Item.Properties()));

    /** Clic derecho a un aldeano con los planos: se vuelve Constructor. */
    public static final RegistryObject<Item> BLUEPRINT = ITEMS.register("blueprint",
            () -> new Item(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> BUILDER_SPAWN_EGG = ITEMS.register("builder_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.BUILDER, 0x8A6A3A, 0x3F7DB5, new Item.Properties()));
}
