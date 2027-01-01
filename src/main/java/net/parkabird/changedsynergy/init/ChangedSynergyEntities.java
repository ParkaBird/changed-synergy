package net.parkabird.changedsynergy.init;

import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.init.ChangedEntities;
import net.ltxprogrammer.changed.init.ChangedItems;
import net.ltxprogrammer.changed.init.ChangedTabs;
import net.ltxprogrammer.changed.item.Syringe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.MissingMappingsEvent;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.entity.CreatureFishingHookVisual;
import net.parkabird.changedsynergy.entity.LatexSilkMoth;
import net.parkabird.changedsynergy.entity.LatexSwordfish;
import net.parkabird.changedsynergy.entity.LatexGrizzly;
import net.parkabird.changedsynergy.entity.LatexBrownBear;
import net.parkabird.changedsynergy.entity.LatexGrayFox;
import net.parkabird.changedsynergy.entity.LatexGrayFoxFemale;
import net.parkabird.changedsynergy.entity.AbstractLatexCattail;
import net.parkabird.changedsynergy.entity.AbstractLatexDragonfly;
import net.parkabird.changedsynergy.entity.AbstractLatexFirefly;
import net.parkabird.changedsynergy.entity.AbstractLatexLilyCat;
import net.parkabird.changedsynergy.entity.LatexCattail;
import net.parkabird.changedsynergy.entity.LatexCattailFemale;
import net.parkabird.changedsynergy.entity.LatexCrimsonCat;
import net.parkabird.changedsynergy.entity.LatexWarpedFox;
import net.parkabird.changedsynergy.entity.NetherForestTraits;
import net.parkabird.changedsynergy.entity.LatexDuck;
import net.parkabird.changedsynergy.entity.LatexDragonfly;
import net.parkabird.changedsynergy.entity.LatexDragonflyFemale;
import net.parkabird.changedsynergy.entity.LatexFirefly;
import net.parkabird.changedsynergy.entity.LatexFireflyFemale;
import net.parkabird.changedsynergy.entity.LatexLilyCat;
import net.parkabird.changedsynergy.entity.LatexLilyCatFemale;
import net.parkabird.changedsynergy.entity.LatexManul;
import net.parkabird.changedsynergy.entity.LatexManulFemale;
import net.parkabird.changedsynergy.entity.LatexMuntjac;
import net.parkabird.changedsynergy.entity.LatexMuntjacFemale;
import net.parkabird.changedsynergy.entity.LatexCervineFusionTaur;
import net.parkabird.changedsynergy.entity.LatexSpottedHyena;
import net.parkabird.changedsynergy.entity.LatexSpidtaur;
import net.parkabird.changedsynergy.entity.WhiteLatexWolfPartial;

/** Entity types owned by Synergy. */
@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ChangedSynergyEntities {
    public static final DeferredRegister<EntityType<?>> REGISTRY =
            DeferredRegister.create(
                    ForgeRegistries.ENTITY_TYPES,
                    ChangedSynergyMod.MOD_ID);

    public static final RegistryObject<EntityType<net.parkabird.changedsynergy.entity.LatexJerboa>> LATEX_JERBOA =
            REGISTRY.register("latex_jerboa",()->EntityType.Builder.<net.parkabird.changedsynergy.entity.LatexJerboa>of(net.parkabird.changedsynergy.entity.LatexJerboa::new,MobCategory.MONSTER)
                    .sized(.55F,1.7F).clientTrackingRange(10).build("changed_synergy:latex_jerboa"));

    public static final RegistryObject<EntityType<net.parkabird.changedsynergy.entity.LatexEagleOwl>> LATEX_EAGLE_OWL =
            REGISTRY.register("latex_eagle_owl",()->EntityType.Builder.<net.parkabird.changedsynergy.entity.LatexEagleOwl>of(
                    net.parkabird.changedsynergy.entity.LatexEagleOwl::new,MobCategory.MONSTER)
                    .sized(.7F,1.93F).clientTrackingRange(10).build(ChangedSynergyMod.MOD_ID+":latex_eagle_owl"));

    public static final RegistryObject<EntityType<LatexSilkMoth>> LATEX_SILK_MOTH_MALE =
            REGISTRY.register("latex_silk_moth_male", () -> EntityType.Builder
                    .<LatexSilkMoth>of(LatexSilkMoth::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.93F)
                    .clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_silk_moth_male"));

    public static final RegistryObject<EntityType<LatexSilkMoth>> LATEX_SILK_MOTH_FEMALE =
            REGISTRY.register("latex_silk_moth_female", () -> EntityType.Builder
                    .<LatexSilkMoth>of(LatexSilkMoth::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.93F)
                    .clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_silk_moth_female"));

    public static final RegistryObject<EntityType<LatexSwordfish>> LATEX_SWORDFISH =
            REGISTRY.register("latex_swordfish", () -> EntityType.Builder
                    .<LatexSwordfish>of(LatexSwordfish::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.93F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_swordfish"));

    public static final RegistryObject<EntityType<LatexMuntjac>> LATEX_MUNTJAC_MALE =
            REGISTRY.register("latex_muntjac_male", () -> EntityType.Builder
                    .<LatexMuntjac>of(LatexMuntjac::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.93F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_muntjac_male"));

    public static final RegistryObject<EntityType<LatexMuntjacFemale>> LATEX_MUNTJAC_FEMALE =
            REGISTRY.register("latex_muntjac_female", () -> EntityType.Builder
                    .<LatexMuntjacFemale>of(LatexMuntjacFemale::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.93F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_muntjac_female"));

    public static final RegistryObject<EntityType<LatexCervineFusionTaur>> LATEX_CERVINE_FUSION_TAUR_MALE =
            REGISTRY.register("latex_cervine_fusion_taur_male", () -> EntityType.Builder
                    .<LatexCervineFusionTaur>of(LatexCervineFusionTaur::male, MobCategory.MONSTER)
                    .sized(1.1F, 2.0F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_cervine_fusion_taur_male"));

    public static final RegistryObject<EntityType<LatexCervineFusionTaur>> LATEX_CERVINE_FUSION_TAUR_FEMALE =
            REGISTRY.register("latex_cervine_fusion_taur_female", () -> EntityType.Builder
                    .<LatexCervineFusionTaur>of(LatexCervineFusionTaur::female, MobCategory.MONSTER)
                    .sized(1.1F, 2.0F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_cervine_fusion_taur_female"));

    public static final RegistryObject<EntityType<LatexSpottedHyena>> LATEX_SPOTTED_HYENA_MALE =
            REGISTRY.register("latex_spotted_hyena_male", () -> EntityType.Builder
                    .<LatexSpottedHyena>of(LatexSpottedHyena::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.93F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_spotted_hyena_male"));

    public static final RegistryObject<EntityType<LatexSpottedHyena>> LATEX_SPOTTED_HYENA_FEMALE =
            REGISTRY.register("latex_spotted_hyena_female", () -> EntityType.Builder
                    .<LatexSpottedHyena>of(LatexSpottedHyena::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.93F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_spotted_hyena_female"));

    public static final RegistryObject<EntityType<LatexSpidtaur>> LATEX_SPIDTAUR =
            REGISTRY.register("latex_spidtaur", () -> EntityType.Builder
                    .<LatexSpidtaur>of(LatexSpidtaur::new, MobCategory.MONSTER)
                    .sized(1.1F, 2.0F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_spidtaur"));

    public static final RegistryObject<EntityType<WhiteLatexWolfPartial>> PURE_WHITE_LATEX_WOLF_PARTIAL =
            REGISTRY.register("pure_white_latex_wolf_partial", () -> EntityType.Builder
                    .<WhiteLatexWolfPartial>of(WhiteLatexWolfPartial::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.93F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":pure_white_latex_wolf_partial"));

    public static final RegistryObject<EntityType<LatexGrizzly>> LATEX_GRIZZLY =
            REGISTRY.register("latex_grizzly", () -> EntityType.Builder
                    .<LatexGrizzly>of(LatexGrizzly::new, MobCategory.MONSTER)
                    .sized(0.8F, 2.3F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_grizzly"));

    public static final RegistryObject<EntityType<LatexBrownBear>> LATEX_BROWN_BEAR =
            REGISTRY.register("latex_brown_bear", () -> EntityType.Builder
                    .<LatexBrownBear>of(LatexBrownBear::new, MobCategory.MONSTER)
                    .sized(0.8F, 2.3F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_brown_bear"));

    public static final RegistryObject<EntityType<LatexManul>> LATEX_MANUL_MALE =
            REGISTRY.register("latex_manul_male", () -> EntityType.Builder
                    .<LatexManul>of(LatexManul::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.93F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_manul_male"));

    public static final RegistryObject<EntityType<LatexManulFemale>> LATEX_MANUL_FEMALE =
            REGISTRY.register("latex_manul_female", () -> EntityType.Builder
                    .<LatexManulFemale>of(LatexManulFemale::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.93F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_manul_female"));

    public static final RegistryObject<EntityType<LatexGrayFox>> LATEX_GRAY_FOX_MALE =
            REGISTRY.register("latex_gray_fox_male", () -> EntityType.Builder
                    .<LatexGrayFox>of(LatexGrayFox::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.93F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_gray_fox_male"));

    public static final RegistryObject<EntityType<LatexGrayFoxFemale>> LATEX_GRAY_FOX_FEMALE =
            REGISTRY.register("latex_gray_fox_female", () -> EntityType.Builder
                    .<LatexGrayFoxFemale>of(LatexGrayFoxFemale::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.93F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_gray_fox_female"));

    public static final RegistryObject<EntityType<LatexLilyCat>> LATEX_LILY_CAT_MALE =
            REGISTRY.register("latex_lily_cat_male", () -> EntityType.Builder
                    .<LatexLilyCat>of(LatexLilyCat::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.93F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_lily_cat_male"));

    public static final RegistryObject<EntityType<LatexLilyCatFemale>> LATEX_LILY_CAT_FEMALE =
            REGISTRY.register("latex_lily_cat_female", () -> EntityType.Builder
                    .<LatexLilyCatFemale>of(LatexLilyCatFemale::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.93F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_lily_cat_female"));

    public static final RegistryObject<EntityType<LatexCattail>> LATEX_CATTAIL_MALE =
            REGISTRY.register("latex_cattail_male", () -> EntityType.Builder
                    .<LatexCattail>of(LatexCattail::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.93F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_cattail_male"));

    public static final RegistryObject<EntityType<LatexCattailFemale>> LATEX_CATTAIL_FEMALE =
            REGISTRY.register("latex_cattail_female", () -> EntityType.Builder
                    .<LatexCattailFemale>of(LatexCattailFemale::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.93F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_cattail_female"));

    public static final RegistryObject<EntityType<LatexCrimsonCat>> LATEX_CRIMSON_CAT_MALE =
            REGISTRY.register("latex_crimson_cat_male", () -> EntityType.Builder
                    .<LatexCrimsonCat>of(LatexCrimsonCat::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.93F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_crimson_cat_male"));

    public static final RegistryObject<EntityType<LatexCrimsonCat>> LATEX_CRIMSON_CAT_FEMALE =
            REGISTRY.register("latex_crimson_cat_female", () -> EntityType.Builder
                    .<LatexCrimsonCat>of(LatexCrimsonCat::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.93F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_crimson_cat_female"));

    public static final RegistryObject<EntityType<LatexWarpedFox>> LATEX_WARPED_FOX_MALE =
            REGISTRY.register("latex_warped_fox_male", () -> EntityType.Builder
                    .<LatexWarpedFox>of(LatexWarpedFox::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.93F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_warped_fox_male"));

    public static final RegistryObject<EntityType<LatexWarpedFox>> LATEX_WARPED_FOX_FEMALE =
            REGISTRY.register("latex_warped_fox_female", () -> EntityType.Builder
                    .<LatexWarpedFox>of(LatexWarpedFox::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.93F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_warped_fox_female"));

    public static final RegistryObject<EntityType<LatexDuck>> LATEX_DUCK_MALE =
            REGISTRY.register("latex_duck_male", () -> EntityType.Builder
                    .<LatexDuck>of(LatexDuck::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.93F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_duck_male"));

    public static final RegistryObject<EntityType<LatexDuck>> LATEX_DUCK_FEMALE =
            REGISTRY.register("latex_duck_female", () -> EntityType.Builder
                    .<LatexDuck>of(LatexDuck::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.93F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_duck_female"));

    public static final RegistryObject<EntityType<LatexDragonfly>> LATEX_DRAGONFLY_MALE =
            REGISTRY.register("latex_dragonfly_male", () -> EntityType.Builder
                    .<LatexDragonfly>of(LatexDragonfly::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.93F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_dragonfly_male"));

    public static final RegistryObject<EntityType<LatexDragonflyFemale>> LATEX_DRAGONFLY_FEMALE =
            REGISTRY.register("latex_dragonfly_female", () -> EntityType.Builder
                    .<LatexDragonflyFemale>of(LatexDragonflyFemale::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.93F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_dragonfly_female"));

    public static final RegistryObject<EntityType<LatexFirefly>> LATEX_FIREFLY_MALE =
            REGISTRY.register("latex_firefly_male", () -> EntityType.Builder
                    .<LatexFirefly>of(LatexFirefly::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.93F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_firefly_male"));

    public static final RegistryObject<EntityType<LatexFireflyFemale>> LATEX_FIREFLY_FEMALE =
            REGISTRY.register("latex_firefly_female", () -> EntityType.Builder
                    .<LatexFireflyFemale>of(LatexFireflyFemale::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.93F).clientTrackingRange(10)
                    .build(ChangedSynergyMod.MOD_ID + ":latex_firefly_female"));

    public static final RegistryObject<EntityType<CreatureFishingHookVisual>>
            CREATURE_FISHING_HOOK = REGISTRY.register(
                    "creature_fishing_hook",
                    () -> EntityType.Builder
                            .<CreatureFishingHookVisual>of(
                                    CreatureFishingHookVisual::new,
                                    MobCategory.MISC)
                            .sized(0.25F, 0.25F)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .build(ChangedSynergyMod.MOD_ID
                                    + ":creature_fishing_hook"));

    private ChangedSynergyEntities() {
    }

    // Before the gendered IDs, these entity and spawn egg paths selected the male body.
    private static final java.util.Set<String> LEGACY_MALES = java.util.Set.of(
            "latex_muntjac", "latex_cervine_fusion_taur", "latex_manul", "latex_gray_fox",
            "latex_lily_cat", "latex_cattail", "latex_firefly", "latex_dragonfly", "latex_silk_moth");

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ChangedSynergyMod.MOD_ID, path);
    }

    public static void registerAliases(RegisterEvent event) {
        if (event.getRegistryKey().equals(ForgeRegistries.ITEMS.getRegistryKey())) {
            var items = (ForgeRegistry<net.minecraft.world.item.Item>) event.<net.minecraft.world.item.Item>getForgeRegistry();
            for (String base : LEGACY_MALES) {
                items.addAlias(id(base + "_spawn_egg"), id(base + "_male_spawn_egg"));
            }
            return;
        }
        if (!event.getRegistryKey().equals(ForgeRegistries.ENTITY_TYPES.getRegistryKey())) return;
        var registry = (ForgeRegistry<EntityType<?>>) event.<EntityType<?>>getForgeRegistry();
        for (String base : LEGACY_MALES) registry.addAlias(id(base), id(base + "_male"));
        registry.addAlias(
                ResourceLocation.parse("changed_synergy:white_latex_wolf_partial"),
                PURE_WHITE_LATEX_WOLF_PARTIAL.getId());
    }

    public static void remapOldEntities(MissingMappingsEvent event) {
        for (var mapping : event.getMappings(ForgeRegistries.ITEMS.getRegistryKey(), ChangedSynergyMod.MOD_ID)) {
            String path = mapping.getKey().getPath();
            if (!path.endsWith("_spawn_egg")) continue;
            String base = path.substring(0, path.length() - "_spawn_egg".length());
            if (LEGACY_MALES.contains(base)) mapping.remap(ForgeRegistries.ITEMS.getValue(id(base + "_male_spawn_egg")));
        }
        for (var mapping : event.getMappings(ForgeRegistries.ENTITY_TYPES.getRegistryKey(), ChangedSynergyMod.MOD_ID)) {
            if (LEGACY_MALES.contains(mapping.getKey().getPath())) {
                mapping.remap(ForgeRegistries.ENTITY_TYPES.getValue(id(mapping.getKey().getPath() + "_male")));
            } else if ("white_latex_wolf_partial".equals(mapping.getKey().getPath())) {
                mapping.remap(PURE_WHITE_LATEX_WOLF_PARTIAL.get());
            }
        }
    }

    @SubscribeEvent
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(LATEX_JERBOA.get(),ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_EAGLE_OWL.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_SILK_MOTH_MALE.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_SILK_MOTH_FEMALE.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_SWORDFISH.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_MUNTJAC_MALE.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_MUNTJAC_FEMALE.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_CERVINE_FUSION_TAUR_MALE.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_CERVINE_FUSION_TAUR_FEMALE.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_SPOTTED_HYENA_MALE.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_SPOTTED_HYENA_FEMALE.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_SPIDTAUR.get(), ChangedEntity.createLatexAttributes().build());
        event.put(PURE_WHITE_LATEX_WOLF_PARTIAL.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_GRIZZLY.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_BROWN_BEAR.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_MANUL_MALE.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_MANUL_FEMALE.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_GRAY_FOX_MALE.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_GRAY_FOX_FEMALE.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_LILY_CAT_MALE.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_LILY_CAT_FEMALE.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_CATTAIL_MALE.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_CATTAIL_FEMALE.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_CRIMSON_CAT_MALE.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_CRIMSON_CAT_FEMALE.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_WARPED_FOX_MALE.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_WARPED_FOX_FEMALE.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_DUCK_MALE.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_DUCK_FEMALE.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_DRAGONFLY_MALE.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_DRAGONFLY_FEMALE.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_FIREFLY_MALE.get(), ChangedEntity.createLatexAttributes().build());
        event.put(LATEX_FIREFLY_FEMALE.get(), ChangedEntity.createLatexAttributes().build());
    }

    @SubscribeEvent
    public static void registerWeaponAttributes(net.minecraftforge.event.entity.EntityAttributeModificationEvent event) {
        var solvent = ForgeRegistries.ATTRIBUTES.getValue(
                ResourceLocation.fromNamespaceAndPath("changed_addon", "latex_solvent_damage_multiplier"));
        if (solvent == null) return;
        // Addon supplies this weapon attribute only to players. Armed mobs need the same native modifier.
        for (var type : event.getTypes()) if (type != EntityType.PLAYER && !event.has(type, solvent)) event.add(type, solvent);
    }

    @SubscribeEvent
    public static void registerSpawnPlacements(SpawnPlacementRegisterEvent event) {
        event.register(LATEX_JERBOA.get(),SpawnPlacements.Type.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,ChangedEntity::checkEntitySpawnRules,SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_EAGLE_OWL.get(),SpawnPlacements.Type.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ChangedEntity::checkEntitySpawnRules,SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_SPOTTED_HYENA_MALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChangedEntity::checkEntitySpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_SPOTTED_HYENA_FEMALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChangedEntity::checkEntitySpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_MUNTJAC_FEMALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChangedEntity::checkEntitySpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_MUNTJAC_MALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChangedEntity::checkEntitySpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_CERVINE_FUSION_TAUR_MALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChangedEntity::checkEntitySpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_CERVINE_FUSION_TAUR_FEMALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChangedEntity::checkEntitySpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_SWORDFISH.get(), SpawnPlacements.Type.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                LatexSwordfish::checkSwordfishSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_SILK_MOTH_MALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChangedEntity::checkEntitySpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_SILK_MOTH_FEMALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChangedEntity::checkEntitySpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_SPIDTAUR.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LatexSpidtaur::checkSpidtaurSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(PURE_WHITE_LATEX_WOLF_PARTIAL.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChangedEntity::checkEntitySpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_GRIZZLY.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChangedEntity::checkEntitySpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_BROWN_BEAR.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChangedEntity::checkEntitySpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_MANUL_MALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChangedEntity::checkEntitySpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_MANUL_FEMALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChangedEntity::checkEntitySpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_GRAY_FOX_MALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChangedEntity::checkEntitySpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_GRAY_FOX_FEMALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChangedEntity::checkEntitySpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_LILY_CAT_MALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChangedEntity::checkEntitySpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_LILY_CAT_FEMALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChangedEntity::checkEntitySpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_CATTAIL_MALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChangedEntity::checkEntitySpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_CATTAIL_FEMALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChangedEntity::checkEntitySpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_CRIMSON_CAT_MALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, NetherForestTraits::canSpawn,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_CRIMSON_CAT_FEMALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, NetherForestTraits::canSpawn,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_WARPED_FOX_MALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, NetherForestTraits::canSpawn,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_WARPED_FOX_FEMALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, NetherForestTraits::canSpawn,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_DUCK_MALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChangedEntity::checkEntitySpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_DUCK_FEMALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChangedEntity::checkEntitySpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_DRAGONFLY_MALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChangedEntity::checkEntitySpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_DRAGONFLY_FEMALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChangedEntity::checkEntitySpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_FIREFLY_MALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChangedEntity::checkEntitySpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(LATEX_FIREFLY_FEMALE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ChangedEntity::checkEntitySpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
    }

    @SubscribeEvent
    public static void registerColors(FMLCommonSetupEvent event) {
        event.enqueueWork(()->ChangedEntities.registerEntityColor(LATEX_JERBOA.getId(),0xC6A676,0xEEE6D4));
        event.enqueueWork(()->ChangedEntities.registerEntityColor(LATEX_EAGLE_OWL.getId(),0x9B784E,0xDED0AF));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_SILK_MOTH_MALE.getId(), 0xEADCC6, 0xB19B7A));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_SILK_MOTH_FEMALE.getId(), 0xEADCC6, 0xB19B7A));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_SWORDFISH.getId(), 0x294960, 0xB7CAD3));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_MUNTJAC_MALE.getId(), 0xB78A5D, 0xE6D4B4));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_MUNTJAC_FEMALE.getId(), 0xB78A5D, 0xE6D4B4));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_CERVINE_FUSION_TAUR_MALE.getId(), 0xC4A178, 0xEDE0C2));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_CERVINE_FUSION_TAUR_FEMALE.getId(), 0xC4A178, 0xEDE0C2));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_SPOTTED_HYENA_MALE.getId(), 0xB18B58, 0x3D302A));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_SPOTTED_HYENA_FEMALE.getId(), 0xB18B58, 0x3D302A));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_SPIDTAUR.getId(), 0x5A534C, 0xE8E2D8));
        // Match Changed pure-white latex beasts (primary 0xFFFFFF, secondary 0xFAFAFA).
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                PURE_WHITE_LATEX_WOLF_PARTIAL.getId(), 0xFFFFFF, 0xFAFAFA));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_GRIZZLY.getId(), 0x6E4931, 0xA8825E));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_BROWN_BEAR.getId(), 0x6A4630, 0xA47A55));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_MANUL_MALE.getId(), 0x8E8E8E, 0xC9C3B4));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_MANUL_FEMALE.getId(), 0x8E8E8E, 0xC9C3B4));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_GRAY_FOX_MALE.getId(), 0x7A7E85, 0xC7C9CC));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_GRAY_FOX_FEMALE.getId(), 0x7A7E85, 0xC7C9CC));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_LILY_CAT_MALE.getId(), AbstractLatexLilyCat.PRIMARY_COLOR, AbstractLatexLilyCat.SECONDARY_COLOR));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_LILY_CAT_FEMALE.getId(), AbstractLatexLilyCat.PRIMARY_COLOR, AbstractLatexLilyCat.SECONDARY_COLOR));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_CATTAIL_MALE.getId(), AbstractLatexCattail.PRIMARY_COLOR, AbstractLatexCattail.SECONDARY_COLOR));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_CATTAIL_FEMALE.getId(), AbstractLatexCattail.PRIMARY_COLOR, AbstractLatexCattail.SECONDARY_COLOR));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_CRIMSON_CAT_MALE.getId(), LatexCrimsonCat.PRIMARY_COLOR, LatexCrimsonCat.SECONDARY_COLOR));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_CRIMSON_CAT_FEMALE.getId(), LatexCrimsonCat.PRIMARY_COLOR, LatexCrimsonCat.SECONDARY_COLOR));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_WARPED_FOX_MALE.getId(), LatexWarpedFox.PRIMARY_COLOR, LatexWarpedFox.SECONDARY_COLOR));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_WARPED_FOX_FEMALE.getId(), LatexWarpedFox.PRIMARY_COLOR, LatexWarpedFox.SECONDARY_COLOR));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_DUCK_MALE.getId(), LatexDuck.PRIMARY_COLOR, LatexDuck.SECONDARY_COLOR));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_DUCK_FEMALE.getId(), LatexDuck.PRIMARY_COLOR, LatexDuck.SECONDARY_COLOR));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_DRAGONFLY_MALE.getId(), AbstractLatexDragonfly.PRIMARY_COLOR, AbstractLatexDragonfly.SECONDARY_COLOR));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_DRAGONFLY_FEMALE.getId(), AbstractLatexDragonfly.PRIMARY_COLOR, AbstractLatexDragonfly.SECONDARY_COLOR));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_FIREFLY_MALE.getId(), AbstractLatexFirefly.PRIMARY_COLOR, AbstractLatexFirefly.SECONDARY_COLOR));
        event.enqueueWork(() -> ChangedEntities.registerEntityColor(
                LATEX_FIREFLY_FEMALE.getId(), AbstractLatexFirefly.PRIMARY_COLOR, AbstractLatexFirefly.SECONDARY_COLOR));
    }

    @SubscribeEvent
    public static void addSpawnEgg(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ChangedSynergyItems.LATEX_JERBOA_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_EAGLE_OWL_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_SILK_MOTH_MALE_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_SILK_MOTH_FEMALE_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_SWORDFISH_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_MUNTJAC_MALE_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_MUNTJAC_FEMALE_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_CERVINE_FUSION_TAUR_MALE_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_CERVINE_FUSION_TAUR_FEMALE_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_SPOTTED_HYENA_MALE_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_SPOTTED_HYENA_FEMALE_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_SPIDTAUR_SPAWN_EGG);
            event.accept(ChangedSynergyItems.PURE_WHITE_LATEX_WOLF_PARTIAL_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_GRIZZLY_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_BROWN_BEAR_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_MANUL_MALE_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_MANUL_FEMALE_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_GRAY_FOX_MALE_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_GRAY_FOX_FEMALE_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_LILY_CAT_MALE_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_LILY_CAT_FEMALE_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_CATTAIL_MALE_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_CATTAIL_FEMALE_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_CRIMSON_CAT_MALE_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_CRIMSON_CAT_FEMALE_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_WARPED_FOX_MALE_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_WARPED_FOX_FEMALE_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_DUCK_MALE_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_DUCK_FEMALE_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_DRAGONFLY_MALE_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_DRAGONFLY_FEMALE_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_FIREFLY_MALE_SPAWN_EGG);
            event.accept(ChangedSynergyItems.LATEX_FIREFLY_FEMALE_SPAWN_EGG);
        }
        if (event.getTabKey().location().equals(ChangedTabs.TAB_CHANGED_CLOTHING.getId())) {
            event.accept(ChangedSynergyItems.DESERT_NOMAD_OUTFIT);
            event.accept(ChangedSynergyItems.EAGLE_OWL_AVIATOR_OUTFIT);
            event.accept(ChangedSynergyItems.FOREST_CANOPY_OUTFIT);
            event.accept(ChangedSynergyItems.CAVE_MINER_OUTFIT);
            event.accept(ChangedSynergyItems.FIELD_COAT);
            event.accept(ChangedSynergyItems.BURROW_SHAWL);
            event.accept(ChangedSynergyItems.HONEY_VEST_OUTFIT);
            event.accept(ChangedSynergyItems.RANGER_OUTFIT);
            event.accept(ChangedSynergyItems.BREAKAWAY_BAND);
            var outfit = new ItemStack(ChangedSynergyItems.HYENA_TRAILCLOTH_OUTFIT.get());
            ItemStack clothesAnchor = null;
            for (var entry : event.getEntries()) if (entry.getKey().is(ChangedItems.WETSUIT.get())) clothesAnchor = entry.getKey();
            if (clothesAnchor == null) event.accept(outfit);
            else event.getEntries().putAfter(clothesAnchor, outfit, net.minecraft.world.item.CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        }
        if (event.getTabKey().location().equals(ChangedTabs.TAB_CHANGED_ITEMS.getId())) {
            for (var form : java.util.List.of(ChangedSynergyTransfurVariants.LATEX_JERBOA.getId(),ChangedSynergyTransfurVariants.LATEX_EAGLE_OWL.getId(),ChangedSynergyTransfurVariants.LATEX_SILK_MOTH_MALE.getId(),
                    ChangedSynergyTransfurVariants.LATEX_SILK_MOTH_FEMALE.getId(),
                    ChangedSynergyTransfurVariants.LATEX_SWORDFISH.getId(),
                    ChangedSynergyTransfurVariants.LATEX_MUNTJAC_MALE.getId(),
                    ChangedSynergyTransfurVariants.LATEX_MUNTJAC_FEMALE.getId(),
                    ChangedSynergyTransfurVariants.LATEX_CERVINE_FUSION_TAUR_MALE.getId(),
                    ChangedSynergyTransfurVariants.LATEX_CERVINE_FUSION_TAUR_FEMALE.getId(),
                    ChangedSynergyTransfurVariants.LATEX_SPOTTED_HYENA_MALE.getId(),
                    ChangedSynergyTransfurVariants.LATEX_SPOTTED_HYENA_FEMALE.getId(),
                    ChangedSynergyTransfurVariants.LATEX_SPIDTAUR.getId(),
                    ChangedSynergyTransfurVariants.PURE_WHITE_LATEX_WOLF_PARTIAL.getId(),
                    ChangedSynergyTransfurVariants.LATEX_GRIZZLY.getId(),
                    ChangedSynergyTransfurVariants.LATEX_BROWN_BEAR.getId(),
                    ChangedSynergyTransfurVariants.LATEX_MANUL_MALE.getId(),
                    ChangedSynergyTransfurVariants.LATEX_MANUL_FEMALE.getId(),
                    ChangedSynergyTransfurVariants.LATEX_GRAY_FOX_MALE.getId(),
                    ChangedSynergyTransfurVariants.LATEX_GRAY_FOX_FEMALE.getId(),
                    ChangedSynergyTransfurVariants.LATEX_LILY_CAT_MALE.getId(),
                    ChangedSynergyTransfurVariants.LATEX_LILY_CAT_FEMALE.getId(),
                    ChangedSynergyTransfurVariants.LATEX_CATTAIL_MALE.getId(),
                    ChangedSynergyTransfurVariants.LATEX_CATTAIL_FEMALE.getId(),
                    ChangedSynergyTransfurVariants.LATEX_CRIMSON_CAT_MALE.getId(),
                    ChangedSynergyTransfurVariants.LATEX_CRIMSON_CAT_FEMALE.getId(),
                    ChangedSynergyTransfurVariants.LATEX_WARPED_FOX_MALE.getId(),
                    ChangedSynergyTransfurVariants.LATEX_WARPED_FOX_FEMALE.getId(),
                    ChangedSynergyTransfurVariants.LATEX_DUCK_MALE.getId(),
                    ChangedSynergyTransfurVariants.LATEX_DUCK_FEMALE.getId(),
                    ChangedSynergyTransfurVariants.LATEX_DRAGONFLY_MALE.getId(),
                    ChangedSynergyTransfurVariants.LATEX_DRAGONFLY_FEMALE.getId(),
                    ChangedSynergyTransfurVariants.LATEX_FIREFLY_MALE.getId(),
                    ChangedSynergyTransfurVariants.LATEX_FIREFLY_FEMALE.getId())) {
                for (var item : java.util.List.of(ChangedItems.LATEX_SYRINGE.get(), ChangedItems.LATEX_FLASK.get(), ChangedItems.LATEX_TIPPED_ARROW.get())) {
                    ItemStack anchor = null;
                    for (var existing : event.getEntries()) if (existing.getKey().is(item)) anchor = existing.getKey();
                    var stack = Syringe.setPureVariant(new ItemStack(item), form);
                    if (anchor == null) event.accept(stack);
                    else event.getEntries().putAfter(anchor, stack, net.minecraft.world.item.CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
                }
            }
        }
    }
}
