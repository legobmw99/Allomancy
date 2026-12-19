package com.legobmw99.allomancy.datagen;

import com.legobmw99.allomancy.Allomancy;
import com.legobmw99.allomancy.modules.combat.item.AmmoType;
import com.legobmw99.allomancy.modules.extras.ExtrasSetup;
import com.legobmw99.allomancy.modules.world.WorldSetup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.advancements.AdvancementProvider;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@EventBusSubscriber(modid = Allomancy.MODID, value = Dist.CLIENT)
public final class DataGenerators {

    @SubscribeEvent
    public static void gatherDatapackEntries(final GatherDataRegistryEntriesEvent event) {
        event
                .add(Registries.DAMAGE_TYPE, context -> Arrays
                        .stream(AmmoType.values())
                        .iterator()
                        .forEachRemaining(d -> context.register(d.type, new DamageType(
                                "allomancy.coin." + d.getSerializedName(), 0.0f))))
                .add(Registries.FEATURE, WorldSetup::bootstrapFeature)
                .add(Registries.PLACED_FEATURE, WorldSetup::bootstrapPlaced)
                .add(Registries.BANNER_PATTERN, ExtrasSetup::bootstrapBanners)
                .add(Registries.STRUCTURE, WorldSetup::bootstrapStructures)
                .add(Registries.TEMPLATE_POOL, WorldSetup::bootstrapTemplatePools)
                .add(Registries.STRUCTURE_SET, WorldSetup::bootstrapStructureSets)
                .add(NeoForgeRegistries.Keys.BIOME_MODIFIERS, WorldSetup::bootstrapBiomeModifier)
                .add(Registries.LOOT_TABLE, new LootTableProvider(Collections.emptySet(),
                                                                  List.of(new LootTableProvider.SubProviderEntry(
                                                                                  BlockLootTables::new,
                                                                                  LootContextParamSets.BLOCK),
                                                                          new LootTableProvider.SubProviderEntry(
                                                                                  StructureLootTables::new,
                                                                                  LootContextParamSets.CHEST))))
                .add(RecipeProvider.asBootstrap(Recipes::new))
                .add(Registries.ADVANCEMENT, new AdvancementProvider(List.of(Advancements::new)));

    }

    @SubscribeEvent
    public static void gatherData(final GatherDataEvent.Client event) {

        event.addProvider(Languages::new);
        event.addProvider(ModelFiles::new);
        event.addProvider(EquipmentAssets::new);
        event.addProvider(ParticleDescriptions::new);

        event.addProvider(LootModifiers::new);

        event.addProvider(TagProvider.Blocks::new);
        event.addProvider(TagProvider.Items::new);
        event.addProvider(TagProvider.Biomes::new);
        event.addProvider(TagProvider.DamageTypes::new);
        event.addProvider(TagProvider.Structures::new);
        event.addProvider(TagProvider.Banners::new);
        event.addProvider(TagProvider.EntityTypes::new);
        event.addProvider(TagProvider.Fluids::new);
    }

    private DataGenerators() {}
}
