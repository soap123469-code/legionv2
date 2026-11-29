package com.legionmod.thelegion;

import com.legionmod.thelegion.entity.BuilderEntity;
import com.legionmod.thelegion.entity.LegionnaireEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, TheLegion.MODID);

    public static final RegistryObject<EntityType<LegionnaireEntity>> LEGIONNAIRE = ENTITIES.register("legionnaire",
            () -> EntityType.Builder.of(LegionnaireEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(10)
                    .build("legionnaire"));

    /** El Constructor: un aldeano normal con traje de albañil que abre el menu de obras. */
    public static final RegistryObject<EntityType<BuilderEntity>> BUILDER = ENTITIES.register("builder",
            () -> EntityType.Builder.of(BuilderEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(10)
                    .build("builder"));
}
