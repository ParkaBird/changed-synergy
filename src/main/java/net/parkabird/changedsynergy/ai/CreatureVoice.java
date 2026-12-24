package net.parkabird.changedsynergy.ai;

import javax.annotation.Nullable;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraftforge.registries.ForgeRegistries;

/** Explicit text voices for known species. Optional mods are identified by registry ID only. */
public final class CreatureVoice {
    private CreatureVoice() {}

    // Keep audio compatibility independent of the larger vocabulary of written calls.
    public static String forText(ChangedEntity speaker, String mood, int index) {
        var id = ForgeRegistries.ENTITY_TYPES.getKey(speaker.getType());
        if (id != null) {
            var body = speaker.getUnderlyingPlayer();
            String voice = forId(id.toString(), mood,
                    body == null ? speaker.isUnderWater() : body.isUnderWater(), index);
            if (voice != null) return voice;
        }
        String family = CreatureIdentity.vocalizationProfile(speaker);
        return switch (family) {
            case "canine" -> "canine_wolf";
            case "feline" -> "feline_small";
            default -> family;
        };
    }

    @Nullable
    static String forId(String id, String mood, boolean submerged, int index) {
        if (submerged && (id.equals("changed:latex_squid_dog_female")
                || id.equals("changed:latex_squid_dog_male")
                || id.equals("changed_addon:latex_dragon_snow_leopard_shark"))) return "aquatic";
        if (id.equals("changed_addon:latex_dragon_snow_leopard_shark")
                && mood.equals("fond")) return "feline_big";
        if (id.equals("changed:latex_stiger") && mood.equals("hostile") && index == 2)
            return "arachnid";

        return switch (id) {
            case "changed:white_latex_wolf_female", "changed:white_latex_wolf_male",
                    "changed:white_wolf_male", "changed:white_wolf_female", "changed:white_latex_knight",
                    "changed:white_latex_knight_fusion", "changed:white_latex_centaur",
                    "changed:pure_white_latex_wolf", "changed:pure_white_latex_cerberus",
                    "changed:dark_latex_wolf_male", "changed:dark_latex_wolf_female",
                    "changed:phage_latex_wolf_male", "changed:phage_latex_wolf_female",
                    "changed:latex_mutant_bloodcell_wolf", "changed:crystal_wolf",
                    "changed:crystal_wolf_horned", "changed:latex_blue_wolf", "changed:gas_wolf_female",
                    "changed:gas_wolf_male", "changed:pooltoy_wolf", "changed:sniper_dog",
                    "changed:latex_keon_wolf", "changed:latex_squid_dog_female",
                    "changed:latex_squid_dog_male", "changed_addon:latex_dazed",
                    "changed_addon:buff_latex_dazed", "changed_addon:puro_kind_male",
                    "changed_addon:puro_kind_female", "changed_addon:wolfy", "changed_addon:fengqi_wolf",
                    "changed_addon:luminara_crystal_being_male", "changed_addon:luminara_crystal_being_female",
                    "changed_addon:latex_border_collie", "changed:latex_mimic_plant" -> "canine_wolf";
            case "changed:latex_purple_fox", "changed:latex_fennec_fox",
                    "changed_synergy:latex_warped_fox_male", "changed_synergy:latex_warped_fox_female",
                    "changed_synergy:latex_gray_fox_male", "changed_synergy:latex_gray_fox_female",
                    "changedvanilla:latex_fox", "changed_addon:white_fox",
                    "changed_addon:latex_snow_fox_male", "changed_addon:latex_snow_fox_female",
                    "changed_addon:bagel", "changed_addon:foxta_foxy", "changed_addon:hayden_fennec_fox",
                    "changed_addon:latex_kitsune_male", "changed_addon:latex_kitsune_female",
                    "changed_addon:exp_1_male", "changed_addon:exp_1_female",
                    "changed_addon:experiment_009", "changed_addon:phoenix_fox_hybrid" -> "canine_fox";
            case "changed:latex_watermelon_cat", "changed:latex_hypno_cat", "changed:latex_medusa_cat",
                    "changed:latex_ming_cat", "changed:latex_siamese_cat", "changed_synergy:latex_manul_male",
                    "changed_synergy:latex_crimson_cat_male", "changed_synergy:latex_crimson_cat_female",
                    "changed_synergy:latex_manul_female", "changed_synergy:latex_cattail_male",
                    "changed_synergy:latex_cattail_female", "changed_synergy:latex_lily_cat_male",
                    "changed_synergy:latex_lily_cat_female", "changedvanilla:latex_cat",
                    "changedvanilla:latex_ocelot", "changed_addon:latex_calico_cat",
                    "changed_addon:crystal_gas_cat_male", "changed_addon:crystal_gas_cat_female",
                    "changed_addon:latex_wind_cat_male", "changed_addon:latex_wind_cat_female",
                    "changed_addon:lynx" -> "feline_small";
            case "changed:latex_snow_leopard_male", "changed:latex_snow_leopard_female",
                    "changed:latex_white_tiger", "changed:gas_tiger", "changed:latex_stiger",
                    "changed_addon:latex_white_snow_leopard_male",
                    "changed_addon:latex_white_snow_leopard_female", "changed_addon:snepsi_leopard",
                    "changed_addon:latex_snep", "changed_addon:latex_snep_feral",
                    "changed_addon:biosynth_snow_leopard_male", "changed_addon:biosynth_snow_leopard_female",
                    "changed_addon:snow_leopard_female_organic",
                    "changed_addon:snow_leopard_male_organic", "changed_addon:exp_2_male",
                    "changed_addon:exp_2_female", "changed_addon:exp_6", "changed_addon:experiment_10",
                    "changed_addon:luminarctic_leopard_male", "changed_addon:luminarctic_leopard_female",
                    "changed_addon:mirror_white_tiger" -> "feline_big";
            case "changed_addon:latex_cheetah_female", "changed_addon:latex_cheetah_male" -> "feline_cheetah";
            case "changed:latex_gnoll_taur", "changed_synergy:latex_spotted_hyena_male",
                    "changed_synergy:latex_spotted_hyena_female" -> "hyena";
            case "changed_synergy:latex_grizzly", "changed_synergy:latex_brown_bear" -> "ursine";
            case "changed:latex_shark_feral", "changed:latex_shark", "changed:latex_shark_male",
                    "changed:latex_shark_female", "changed:latex_tiger_shark",
                    "changed:latex_mermaid_shark", "changed:latex_siren", "changed:latex_eel",
                    "changed:latex_manta_ray_female", "changed:latex_manta_ray_male",
                    "changed_synergy:latex_swordfish", "changed_addon:latex_squid_tiger_shark",
                    "changed_addon:latex_kayla_shark" -> "aquatic";
            case "changed:latex_orca" -> "cetacean";
            case "changed:latex_alien", "changed:latex_golden_dragon", "changed:latex_red_dragon",
                    "changed:latex_blue_dragon", "changed:dark_dragon", "changed:dark_latex_yufeng",
                    "changed:dark_latex_double_yufeng", "changed:beifeng", "changed:latex_pink_wyvern",
                    "changed:latex_pink_yuin_dragon", "changed:latex_traffic_cone_dragon",
                    "changed:latex_leaf", "changed_addon:luminara_flower_beast",
                    "changed_addon:dark_latex_yufeng_queen",
                    "changed_addon:latex_dragon_snow_leopard_shark" -> "draconic";
            case "changed_synergy:latex_duck_male", "changed_synergy:latex_duck_female",
                    "changed_addon:avali", "changed_addon:avali_zergodmaster" -> "avian";
            case "changed:latex_crow" -> "corvid";
            case "changedvanilla:latex_chicken" -> "chicken";
            case "changed_synergy:latex_eagle_owl" -> "owl";
            case "changed:latex_deer", "changed:latex_pink_deer", "changed_synergy:latex_muntjac_male",
                    "changed_synergy:latex_muntjac_female", "changed_synergy:latex_cervine_fusion_taur_male",
                    "changed_synergy:latex_cervine_fusion_taur_female" -> "cervid";
            case "changed:latex_yuin", "changedvanilla:latex_sheep" -> "caprine";
            case "changedvanilla:latex_cow" -> "bovine";
            case "changedvanilla:latex_pig" -> "pig";
            case "changed:latex_squirrel", "changed_synergy:latex_jerboa" -> "small_mammal";
            case "changed:latex_red_panda", "changed:latex_raccoon", "changed:latex_otter",
                    "changed:gas_skunk", "changed_addon:mongoose", "changed_addon:pink_cyan_skunk"
                    -> "small_carnivore";
            case "changed:latex_rabbit_female", "changed:latex_rabbit_male", "changed_addon:buny" -> "lagomorph";
            case "changed:latex_bee", "changed:latex_moth", "changed_synergy:latex_silk_moth_male", "changed_synergy:latex_silk_moth_female",
                    "changed_synergy:latex_dragonfly_male", "changed_synergy:latex_dragonfly_female",
                    "changed_synergy:latex_firefly_male", "changed_synergy:latex_firefly_female" -> "insect";
            case "changed_synergy:latex_spidtaur", "changedvanilla:latex_spider" -> "arachnid";
            case "changed:latex_translucent_lizard", "changed:green_lizard", "changed:latex_kobold",
                    "changed_addon:blue_lizard" -> "reptile";
            case "changed:latex_crocodile" -> "crocodilian";
            case "changed:latex_snake" -> "serpent";
            case "changed_addon:reyn", "changed_addon:protogen",
                    "changed_addon:protogen_0senia0", "changed_addon:borealis_male",
                    "changed_addon:borealis_female", "changed_addon:prototype" -> "hybrid";
            case "changedvanilla:latex_creeper" -> "creeper";
            case "changed:dark_latex_wolf_partial", "changed_synergy:pure_white_latex_wolf_partial",
                    "changedvanilla:latex_fox_partial", "changed_addon:latex_snow_leopard_partial",
                    "changed:latex_human" -> "humanoid";
            case "changedvanilla:latex_zombie" -> "zombie";
            case "changedvanilla:latex_skeleton" -> "skeleton";
            case "changed:milk_pudding", "changedvanilla:latex_slime" -> "slime";
            case "changed:headless_knight" -> "silent";
            default -> null; // Custom latex and unlisted species use the body-based fallback.
        };
    }
}
