package net.parkabird.changedsynergy.init;

import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.beast.LatexTaur;
import net.ltxprogrammer.changed.entity.variant.TransfurVariant;
import net.ltxprogrammer.changed.init.ChangedRegistry;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.MissingMappingsEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.entity.LatexSilkMoth;
import net.parkabird.changedsynergy.entity.LatexSwordfish;
import net.parkabird.changedsynergy.entity.LatexCattail;
import net.parkabird.changedsynergy.entity.LatexCattailFemale;
import net.parkabird.changedsynergy.entity.LatexCrimsonCat;
import net.parkabird.changedsynergy.entity.LatexWarpedFox;
import net.parkabird.changedsynergy.entity.LatexDuck;
import net.parkabird.changedsynergy.entity.LatexDragonfly;
import net.parkabird.changedsynergy.entity.LatexDragonflyFemale;
import net.parkabird.changedsynergy.entity.LatexFirefly;
import net.parkabird.changedsynergy.entity.LatexFireflyFemale;
import net.parkabird.changedsynergy.entity.LatexGrayFox;
import net.parkabird.changedsynergy.entity.LatexGrayFoxFemale;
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
import net.ltxprogrammer.changed.entity.TransfurMode;
import net.ltxprogrammer.changed.init.ChangedAbilities;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Creeper;

public final class ChangedSynergyTransfurVariants {
    public static final DeferredRegister<TransfurVariant<?>> REGISTRY =
            ChangedRegistry.TRANSFUR_VARIANT.createDeferred(ChangedSynergyMod.MOD_ID);

    public static final RegistryObject<TransfurVariant<net.parkabird.changedsynergy.entity.LatexEagleOwl>> LATEX_EAGLE_OWL =
            REGISTRY.register("form_latex_eagle_owl",()->TransfurVariant.Builder
                    .<net.parkabird.changedsynergy.entity.LatexEagleOwl>of(ChangedSynergyEntities.LATEX_EAGLE_OWL)
                    .addAbility(ChangedSynergyAbilities::wingFlap).extraJumps(4).glide().nightVision().addAbility(net.ltxprogrammer.changed.init.ChangedAbilities.TOGGLE_NIGHT_VISION).build());

    public static final RegistryObject<TransfurVariant<LatexSilkMoth>> LATEX_SILK_MOTH_MALE =
            REGISTRY.register("form_latex_silk_moth/male", () -> TransfurVariant.Builder
                    .<LatexSilkMoth>of(ChangedSynergyEntities.LATEX_SILK_MOTH_MALE)
                    .replicating()
                    .extraJumps(6)
                    .extraHands()
                    .addAbility(ChangedSynergyAbilities.SPIN_SILK)
                    .build());

    public static final RegistryObject<TransfurVariant<LatexSilkMoth>> LATEX_SILK_MOTH_FEMALE =
            REGISTRY.register("form_latex_silk_moth/female", () -> TransfurVariant.Builder
                    .<LatexSilkMoth>of(ChangedSynergyEntities.LATEX_SILK_MOTH_FEMALE)
                    .absorbing()
                    .extraJumps(6)
                    .extraHands()
                    .addAbility(ChangedSynergyAbilities.SPIN_SILK)
                    .build());

    private ChangedSynergyTransfurVariants() {
    }

    public static final RegistryObject<TransfurVariant<net.parkabird.changedsynergy.entity.LatexJerboa>> LATEX_JERBOA =
            REGISTRY.register("form_latex_jerboa",()->TransfurVariant.Builder.<net.parkabird.changedsynergy.entity.LatexJerboa>of(ChangedSynergyEntities.LATEX_JERBOA).build());

    public static final RegistryObject<TransfurVariant<LatexSwordfish>> LATEX_SWORDFISH =
            REGISTRY.register("form_latex_swordfish", () -> TransfurVariant.Builder
                    .<LatexSwordfish>of(ChangedSynergyEntities.LATEX_SWORDFISH)
                    .gills().absorbing().addAbility(ChangedSynergyAbilities.SWORDFISH_RUSH).build());

    public static final RegistryObject<TransfurVariant<LatexMuntjac>> LATEX_MUNTJAC_MALE =
            REGISTRY.register("form_latex_muntjac/male", () -> TransfurVariant.Builder
                    .<LatexMuntjac>of(ChangedSynergyEntities.LATEX_MUNTJAC_MALE).build());

    public static final RegistryObject<TransfurVariant<LatexMuntjacFemale>> LATEX_MUNTJAC_FEMALE =
            REGISTRY.register("form_latex_muntjac/female", () -> TransfurVariant.Builder
                    .<LatexMuntjacFemale>of(ChangedSynergyEntities.LATEX_MUNTJAC_FEMALE).build());

    // Changed's rideable() grants Access Chest to the player carrying the pack.
    private static <T extends ChangedEntity & LatexTaur<T>> TransfurVariant.Builder<T> taur(
            RegistryObject<EntityType<T>> type) {
        return TransfurVariant.Builder.of(type).quadrupedal().cameraZOffset(7.0F / 16.0F).rideable();
    }

    public static final RegistryObject<TransfurVariant<LatexCervineFusionTaur>> LATEX_CERVINE_FUSION_TAUR_MALE =
            REGISTRY.register("form_latex_cervine_fusion_taur/male",
                    () -> taur(ChangedSynergyEntities.LATEX_CERVINE_FUSION_TAUR_MALE).build());

    public static final RegistryObject<TransfurVariant<LatexCervineFusionTaur>> LATEX_CERVINE_FUSION_TAUR_FEMALE =
            REGISTRY.register("form_latex_cervine_fusion_taur/female",
                    () -> taur(ChangedSynergyEntities.LATEX_CERVINE_FUSION_TAUR_FEMALE).build());

    public static final RegistryObject<TransfurVariant<LatexSpottedHyena>> LATEX_SPOTTED_HYENA_MALE =
            REGISTRY.register("form_latex_spotted_hyena/male", () -> TransfurVariant.Builder
                    .<LatexSpottedHyena>of(ChangedSynergyEntities.LATEX_SPOTTED_HYENA_MALE).build());

    public static final RegistryObject<TransfurVariant<LatexSpottedHyena>> LATEX_SPOTTED_HYENA_FEMALE =
            REGISTRY.register("form_latex_spotted_hyena/female", () -> TransfurVariant.Builder
                    .<LatexSpottedHyena>of(ChangedSynergyEntities.LATEX_SPOTTED_HYENA_FEMALE).build());

    public static final RegistryObject<TransfurVariant<LatexSpidtaur>> LATEX_SPIDTAUR =
            REGISTRY.register("form_latex_spidtaur", () -> taur(ChangedSynergyEntities.LATEX_SPIDTAUR)
                    .canClimb()
                    .extraHands()
                    .nightVision()
                    .addAbility(ChangedAbilities.CREATE_COBWEB)
                    .addAbility(ChangedAbilities.TOGGLE_NIGHT_VISION)
                    .build());

    public static final RegistryObject<TransfurVariant<WhiteLatexWolfPartial>> PURE_WHITE_LATEX_WOLF_PARTIAL =
            REGISTRY.register("form_pure_white_latex_wolf_partial", () -> TransfurVariant.Builder
                    .<WhiteLatexWolfPartial>of(ChangedSynergyEntities.PURE_WHITE_LATEX_WOLF_PARTIAL)
                    .scares(AbstractSkeleton.class)
                    .transfurMode(TransfurMode.NONE)
                    .build());

    public static final RegistryObject<TransfurVariant<net.parkabird.changedsynergy.entity.LatexGrizzly>> LATEX_GRIZZLY =
            REGISTRY.register("form_latex_grizzly", () -> TransfurVariant.Builder
                    .<net.parkabird.changedsynergy.entity.LatexGrizzly>of(ChangedSynergyEntities.LATEX_GRIZZLY)
                    .addAbility(ChangedSynergyAbilities.GRIZZLY_CLAWS)
                    .build());

    public static final RegistryObject<TransfurVariant<net.parkabird.changedsynergy.entity.LatexBrownBear>> LATEX_BROWN_BEAR =
            REGISTRY.register("form_latex_brown_bear", () -> TransfurVariant.Builder
                    .<net.parkabird.changedsynergy.entity.LatexBrownBear>of(ChangedSynergyEntities.LATEX_BROWN_BEAR)
                    .addAbility(ChangedSynergyAbilities.GRIZZLY_CLAWS)
                    .build());

    public static final RegistryObject<TransfurVariant<LatexManul>> LATEX_MANUL_MALE =
            REGISTRY.register("form_latex_manul/male", () -> TransfurVariant.Builder
                    .<LatexManul>of(ChangedSynergyEntities.LATEX_MANUL_MALE)
                    .scares(Creeper.class)
                    .nightVision()
                    .addAbility(ChangedAbilities.TOGGLE_NIGHT_VISION)
                    .addAbility(ChangedSynergyAbilities.MANUL_CROUCH_REST)
                    .build());

    public static final RegistryObject<TransfurVariant<LatexManulFemale>> LATEX_MANUL_FEMALE =
            REGISTRY.register("form_latex_manul/female", () -> TransfurVariant.Builder
                    .<LatexManulFemale>of(ChangedSynergyEntities.LATEX_MANUL_FEMALE)
                    .scares(Creeper.class)
                    .nightVision()
                    .addAbility(ChangedAbilities.TOGGLE_NIGHT_VISION)
                    .addAbility(ChangedSynergyAbilities.MANUL_CROUCH_REST)
                    .absorbing()
                    .build());

    public static final RegistryObject<TransfurVariant<LatexGrayFox>> LATEX_GRAY_FOX_MALE =
            REGISTRY.register("form_latex_gray_fox/male", () -> TransfurVariant.Builder
                    .<LatexGrayFox>of(ChangedSynergyEntities.LATEX_GRAY_FOX_MALE)
                    .canClimb()
                    .build());

    public static final RegistryObject<TransfurVariant<LatexGrayFoxFemale>> LATEX_GRAY_FOX_FEMALE =
            REGISTRY.register("form_latex_gray_fox/female", () -> TransfurVariant.Builder
                    .<LatexGrayFoxFemale>of(ChangedSynergyEntities.LATEX_GRAY_FOX_FEMALE)
                    .canClimb()
                    .absorbing()
                    .build());

    public static final RegistryObject<TransfurVariant<LatexLilyCat>> LATEX_LILY_CAT_MALE =
            REGISTRY.register("form_latex_lily_cat/male", () -> TransfurVariant.Builder
                    .<LatexLilyCat>of(ChangedSynergyEntities.LATEX_LILY_CAT_MALE)
                    .gills()
                    .replicating()
                    .scares(Creeper.class)
                    .addAbility(ChangedSynergyAbilities.INFUSE_LILY_PAD)
                    .build());

    public static final RegistryObject<TransfurVariant<LatexLilyCatFemale>> LATEX_LILY_CAT_FEMALE =
            REGISTRY.register("form_latex_lily_cat/female", () -> TransfurVariant.Builder
                    .<LatexLilyCatFemale>of(ChangedSynergyEntities.LATEX_LILY_CAT_FEMALE)
                    .gills()
                    .absorbing()
                    .scares(Creeper.class)
                    .addAbility(ChangedSynergyAbilities.INFUSE_LILY_PAD)
                    .build());

    public static final RegistryObject<TransfurVariant<LatexCattail>> LATEX_CATTAIL_MALE =
            REGISTRY.register("form_latex_cattail/male", () -> TransfurVariant.Builder
                    .<LatexCattail>of(ChangedSynergyEntities.LATEX_CATTAIL_MALE)
                    .replicating()
                    .scares(Creeper.class)
                    .build());

    public static final RegistryObject<TransfurVariant<LatexCattailFemale>> LATEX_CATTAIL_FEMALE =
            REGISTRY.register("form_latex_cattail/female", () -> TransfurVariant.Builder
                    .<LatexCattailFemale>of(ChangedSynergyEntities.LATEX_CATTAIL_FEMALE)
                    .absorbing()
                    .scares(Creeper.class)
                    .build());

    public static final RegistryObject<TransfurVariant<LatexCrimsonCat>> LATEX_CRIMSON_CAT_MALE =
            REGISTRY.register("form_latex_crimson_cat/male", () -> TransfurVariant.Builder
                    .<LatexCrimsonCat>of(ChangedSynergyEntities.LATEX_CRIMSON_CAT_MALE)
                    .replicating()
                    .scares(Creeper.class)
                    .build());

    public static final RegistryObject<TransfurVariant<LatexCrimsonCat>> LATEX_CRIMSON_CAT_FEMALE =
            REGISTRY.register("form_latex_crimson_cat/female", () -> TransfurVariant.Builder
                    .<LatexCrimsonCat>of(ChangedSynergyEntities.LATEX_CRIMSON_CAT_FEMALE)
                    .absorbing()
                    .scares(Creeper.class)
                    .build());

    public static final RegistryObject<TransfurVariant<LatexWarpedFox>> LATEX_WARPED_FOX_MALE =
            REGISTRY.register("form_latex_warped_fox/male", () -> TransfurVariant.Builder
                    .<LatexWarpedFox>of(ChangedSynergyEntities.LATEX_WARPED_FOX_MALE)
                    .replicating()
                    .build());

    public static final RegistryObject<TransfurVariant<LatexWarpedFox>> LATEX_WARPED_FOX_FEMALE =
            REGISTRY.register("form_latex_warped_fox/female", () -> TransfurVariant.Builder
                    .<LatexWarpedFox>of(ChangedSynergyEntities.LATEX_WARPED_FOX_FEMALE)
                    .absorbing()
                    .build());

    public static final RegistryObject<TransfurVariant<LatexDuck>> LATEX_DUCK_MALE =
            REGISTRY.register("form_latex_duck/male", () -> TransfurVariant.Builder
                    .<LatexDuck>of(ChangedSynergyEntities.LATEX_DUCK_MALE)
                    .replicating()
                    .extraJumps(3)
                    .glide()
                    .build());

    public static final RegistryObject<TransfurVariant<LatexDuck>> LATEX_DUCK_FEMALE =
            REGISTRY.register("form_latex_duck/female", () -> TransfurVariant.Builder
                    .<LatexDuck>of(ChangedSynergyEntities.LATEX_DUCK_FEMALE)
                    .absorbing()
                    .extraJumps(3)
                    .glide()
                    .build());

    public static final RegistryObject<TransfurVariant<LatexDragonfly>> LATEX_DRAGONFLY_MALE =
            REGISTRY.register("form_latex_dragonfly/male", () -> TransfurVariant.Builder
                    .<LatexDragonfly>of(ChangedSynergyEntities.LATEX_DRAGONFLY_MALE)
                    .replicating()
                    .extraJumps(6)
                    .glide()
                    .build());

    public static final RegistryObject<TransfurVariant<LatexDragonflyFemale>> LATEX_DRAGONFLY_FEMALE =
            REGISTRY.register("form_latex_dragonfly/female", () -> TransfurVariant.Builder
                    .<LatexDragonflyFemale>of(ChangedSynergyEntities.LATEX_DRAGONFLY_FEMALE)
                    .absorbing()
                    .extraJumps(6)
                    .glide()
                    .build());

    public static final RegistryObject<TransfurVariant<LatexFirefly>> LATEX_FIREFLY_MALE =
            REGISTRY.register("form_latex_firefly/male", () -> TransfurVariant.Builder
                    .<LatexFirefly>of(ChangedSynergyEntities.LATEX_FIREFLY_MALE)
                    .replicating()
                    .extraJumps(6)
                    .extraHands()
                    .addAbility(ChangedSynergyAbilities.FIREFLY_BIOLUMINESCENCE)
                    .build());

    public static final RegistryObject<TransfurVariant<LatexFireflyFemale>> LATEX_FIREFLY_FEMALE =
            REGISTRY.register("form_latex_firefly/female", () -> TransfurVariant.Builder
                    .<LatexFireflyFemale>of(ChangedSynergyEntities.LATEX_FIREFLY_FEMALE)
                    .absorbing()
                    .extraJumps(6)
                    .extraHands()
                    .addAbility(ChangedSynergyAbilities.FIREFLY_BIOLUMINESCENCE)
                    .build());

    public static void registerAliases(RegisterEvent event) {
        if (!event.getRegistryKey().equals(ChangedRegistry.TRANSFUR_VARIANT.get().getRegistryKey())) return;
        var registry = (ForgeRegistry<TransfurVariant<?>>)event.<TransfurVariant<?>>getForgeRegistry();
        registry.addAlias(ResourceLocation.parse("changed_synergy:form_latex_silk_moth"), LATEX_SILK_MOTH_MALE.getId());
        registry.addAlias(ResourceLocation.parse("changed_synergy:form_latex_muntjac"), LATEX_MUNTJAC_MALE.getId());
        registry.addAlias(ResourceLocation.parse("changed_synergy:form_latex_muntjac_female"), LATEX_MUNTJAC_FEMALE.getId());
        registry.addAlias(
                ResourceLocation.parse("changed_synergy:form_white_latex_wolf_partial"),
                PURE_WHITE_LATEX_WOLF_PARTIAL.getId());
    }

    /** Saved Synergy state also compares form strings without going through the registry. */
    public static String canonicalFormId(String id) {
        // Addon renamed Snep's public form in 2.9.9. The new ID also
        // exists as a different variant in 2.9.2c, so prefer the original.
        if ("changed_addon:form_latex_snep".equals(id)) {
            var registry = ChangedRegistry.TRANSFUR_VARIANT.get();
            var replacement = ResourceLocation.parse("changed_addon:form_latex_snep_feral");
            if (!registry.containsKey(ResourceLocation.parse(id)) && registry.containsKey(replacement)) {
                return replacement.toString();
            }
        }
        return net.parkabird.changedsynergy.block.TrappedPillowTagRules.canonicalFormId(id);
    }

    public static void remapOldForms(MissingMappingsEvent event) {
        for (var mapping : event.<TransfurVariant<?>>getMappings(ChangedRegistry.TRANSFUR_VARIANT.get().getRegistryKey(), ChangedSynergyMod.MOD_ID)) {
            switch (mapping.getKey().getPath()) {
                case "form_latex_silk_moth" -> mapping.remap(LATEX_SILK_MOTH_MALE.get());
                case "form_latex_muntjac" -> mapping.remap(LATEX_MUNTJAC_MALE.get());
                case "form_latex_muntjac_female" -> mapping.remap(LATEX_MUNTJAC_FEMALE.get());
                case "form_white_latex_wolf_partial" -> mapping.remap(PURE_WHITE_LATEX_WOLF_PARTIAL.get());
            }
        }
    }
}
