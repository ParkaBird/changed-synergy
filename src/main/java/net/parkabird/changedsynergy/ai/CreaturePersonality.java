package net.parkabird.changedsynergy.ai;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.TamableLatexEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraftforge.registries.ForgeRegistries;
import net.parkabird.changedsynergy.ChangedSynergyConfig;
import net.parkabird.changedsynergy.advancement.SynergyAdvancements;
import net.parkabird.changedsynergy.init.ChangedSynergyGameRules;

/**
 * Stable per-creature traits and compact long-term memories of individual
 * players. All data lives on the creature so it survives saves and dimension
 * changes without a separate capability.
 */
public final class CreaturePersonality {
    private static final String ROOT = "ChangedSynergyPersonality";
    private static final String DATA_VERSION = "Version";
    private static final String TRAIT_MASK = "Traits";
    private static final String DOMINANT_TRAIT = "DominantTrait";
    private static final String MEMORIES = "PlayerMemories";
    private static final String ENCOUNTERS = "Encounters";
    private static final String PATS_RECEIVED = "PatsReceived";
    private static final String PATS_GIVEN = "PatsGiven";
    private static final String GIFT_FAVOR = "GiftFavor";
    private static final String PLAYS_TOGETHER = "PlaysTogether";
    private static final String LAST_PLAYED = "LastPlayed";
    private static final String HARM = "Harm";
    private static final String AFFECTION_ADJUSTMENT = "AffectionAdjustment";
    private static final String AFFECTION = "Affection";
    private static final String CARE_ALLOWANCE = "CareAllowance";
    private static final String NEXT_CARE = "NextCareGainAt";
    private static final String NEXT_GIFT = "NextGiftAt";
    private static final String BOND_RECOGNIZED = "BondRecognized";
    private static final String POSITIVE_GAIN_REMAINDER =
            "PositiveGainRemainder";
    private static final String WITNESSED_KIN_KILLS = "WitnessedKinKills";
    private static final String RELATIONSHIP = "Relationship";
    private static final String RELATIONSHIP_SINCE = "RelationshipSince";
    private static final String NATIVE_PET_RECOGNIZED = "NativePetRecognized";
    private static final String SOCIAL_PARTNER = "SocialPartner";
    private static final String LAST_COUNTED_ENCOUNTER = "LastCountedEncounter";
    private static final String LAST_INTERACTION = "LastInteraction";
    private static final String RESCUE_CONCERN = "RescueConcern";
    private static final String LAST_RESCUE_CONCERN = "LastRescueConcern";
    private static final String RESCUE_CONCERN_UPDATED = "RescueConcernUpdated";
    private static final int CURRENT_VERSION = 7;
    private static final int MAX_PLAYER_MEMORIES = 64;
    private static final long ENCOUNTER_INTERVAL = 1200L;
    private static final long RESCUE_CONCERN_INTERVAL = 1200L;
    private static final long RESCUE_CONCERN_DECAY_INTERVAL = 72000L;

    private CreaturePersonality() {
    }

    public enum Trait {
        CURIOUS,
        CAUTIOUS,
        PROTECTIVE,
        SHOW_OFF,
        CALM,
        COMPETITIVE,
        PLAYFUL,
        SENSITIVE,
        POLITE;

        public boolean behaviorOnly() { return this == PLAYFUL || this == POLITE; }

        public String dialogueKey() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** Assigns two or three unique traits if the creature has no valid personality yet. */
    public static void ensure(ChangedEntity mob) {
        if (!personalityEnabled(mob)) {
            return;
        }
        CompoundTag personality = data(mob);
        int storedVersion = personality.getInt(DATA_VERSION);
        int mask = personality.getInt(TRAIT_MASK);
        int validMask = (1 << Trait.values().length) - 1;
        int count = Integer.bitCount(mask & validMask);
        if (mask != (mask & validMask) || count < 2 || count > 3) {
            RandomSource random = RandomSource.create(personalitySeed(mob));
            int wanted = random.nextFloat() < 0.45F ? 3 : 2;
            mask = 0;
            while (Integer.bitCount(mask) < wanted) {
                Trait candidate = Trait.values()[random.nextInt(Trait.values().length)];
                if (candidate == Trait.PLAYFUL && (mask & 1 << Trait.POLITE.ordinal()) != 0
                        || candidate == Trait.POLITE && (mask & 1 << Trait.PLAYFUL.ordinal()) != 0) continue;
                mask |= 1 << candidate.ordinal();
            }
            personality.putInt(TRAIT_MASK, mask);
        } else if (storedVersion < 3 && (mask & 1 << Trait.POLITE.ordinal()) == 0) {
            mask = migratePoliteTrait(mob, personality, mask);
            personality.putInt(TRAIT_MASK, mask);
        }

        int playful = 1 << Trait.PLAYFUL.ordinal(), polite = 1 << Trait.POLITE.ordinal();
        if ((mask & playful) != 0 && (mask & polite) != 0) {
            int previous = personality.getInt(DOMINANT_TRAIT);
            boolean keepPlayful = previous == Trait.PLAYFUL.ordinal()
                    || previous != Trait.POLITE.ordinal() && (mix64(personalitySeed(mob)) & 1) == 0;
            mask &= ~(keepPlayful ? polite : playful);
            if (Integer.bitCount(mask) < 2) mask |= 1 << Trait.CALM.ordinal();
        }
        personality.putInt(TRAIT_MASK, mask);
        personality.putInt(DATA_VERSION, CURRENT_VERSION);
        int dominant = personality.getInt(DOMINANT_TRAIT);
        if (!personality.contains(DOMINANT_TRAIT, Tag.TAG_INT)
                || dominant < 0 || dominant >= Trait.values().length
                || (mask & 1 << dominant) == 0) {
            personality.putInt(DOMINANT_TRAIT, selectDominantTrait(mob, mask));
        }
    }

    public static List<Trait> traits(ChangedEntity mob) {
        if (!personalityEnabled(mob)) {
            return List.of();
        }
        ensure(mob);
        int mask = data(mob).getInt(TRAIT_MASK);
        List<Trait> traits = new ArrayList<>(3);
        for (Trait trait : Trait.values()) {
            if ((mask & 1 << trait.ordinal()) != 0) {
                traits.add(trait);
            }
        }
        return List.copyOf(traits);
    }

    static Trait secondaryTraitForPreset(Trait dominant) {
        return (dominant == Trait.PLAYFUL || dominant == Trait.POLITE)
                ? Trait.CALM : Trait.POLITE;
    }

    public static void setNpcPreset(ChangedEntity mob, Trait dominant) {
        ensure(mob);
        Trait secondary = secondaryTraitForPreset(dominant);
        var preset=data(mob);preset.putInt(TRAIT_MASK,1<<dominant.ordinal()|1<<secondary.ordinal());
        preset.putInt(DOMINANT_TRAIT,dominant.ordinal());preset.putInt(DATA_VERSION,CURRENT_VERSION);
    }

    public static boolean has(ChangedEntity mob, Trait trait) {
        if (!personalityEnabled(mob)) {
            return false;
        }
        ensure(mob);
        return (data(mob).getInt(TRAIT_MASK) & 1 << trait.ordinal()) != 0;
    }

    /**
     * The strongest visible trait is fixed for the lifetime of the creature.
     * Secondary traits still shape AI values but do not compete for each line.
     */
    public static Trait dominantTrait(ChangedEntity mob) {
        if (!personalityEnabled(mob)) {
            return Trait.CALM;
        }
        ensure(mob);
        return Trait.values()[data(mob).getInt(DOMINANT_TRAIT)];
    }

    /** Explicit choices also allow the normally secondary playful/polite traits as primary. */
    public static void setDominantTrait(ChangedEntity mob, Trait trait) {
        ensure(mob);
        CompoundTag personality = data(mob);
        int dominant = personality.getInt(DOMINANT_TRAIT);
        int mask = personality.getInt(TRAIT_MASK) | 1 << trait.ordinal();
        if (trait.behaviorOnly()) {
            mask &= ~(1 << (trait == Trait.PLAYFUL ? Trait.POLITE : Trait.PLAYFUL).ordinal());
            if (Integer.bitCount(mask) > 3) {
                for (Trait secondary : Trait.values()) {
                    if (secondary != trait && secondary.ordinal() != dominant && (mask & 1 << secondary.ordinal()) != 0) {
                        mask &= ~(1 << secondary.ordinal()); break;
                    }
                }
            }
        } else {
            if (Integer.bitCount(mask) > 3) mask &= ~(1 << dominant);
        }
        personality.putInt(DOMINANT_TRAIT, trait.ordinal());
        personality.putInt(TRAIT_MASK, mask);
        personality.putInt(DATA_VERSION, CURRENT_VERSION);
        ensure(mob);
    }

    /** Alters detection persistence without changing the entity's native melee speed. */
    public static double pursuitRangeMultiplier(ChangedEntity mob) {
        double value = 1.0D;
        if (has(mob, Trait.CURIOUS)) value *= 1.12D;
        if (has(mob, Trait.CAUTIOUS)) value *= 0.90D;
        if (has(mob, Trait.PROTECTIVE)) value *= 1.06D;
        if (has(mob, Trait.SHOW_OFF)) value *= 1.04D;
        if (has(mob, Trait.COMPETITIVE)) value *= 1.15D;
        if (has(mob, Trait.SENSITIVE)) value *= 0.90D;
        if (has(mob, Trait.POLITE)) value *= 0.94D;
        return Mth.clamp(value, 0.78D, 1.28D);
    }

    public static double lostSightGraceMultiplier(ChangedEntity mob) {
        double value = 1.0D;
        if (has(mob, Trait.CURIOUS)) value *= 1.20D;
        if (has(mob, Trait.CAUTIOUS)) value *= 0.78D;
        if (has(mob, Trait.CALM)) value *= 1.22D;
        if (has(mob, Trait.COMPETITIVE)) value *= 1.15D;
        if (has(mob, Trait.SENSITIVE)) value *= 0.86D;
        return Mth.clamp(value, 0.65D, 1.55D);
    }

    public static double searchDurationMultiplier(ChangedEntity mob) {
        double value = 1.0D;
        if (has(mob, Trait.CURIOUS)) value *= 1.30D;
        if (has(mob, Trait.CAUTIOUS)) value *= 0.88D;
        if (has(mob, Trait.PROTECTIVE)) value *= 1.12D;
        if (has(mob, Trait.CALM)) value *= 1.15D;
        if (has(mob, Trait.COMPETITIVE)) value *= 1.22D;
        if (has(mob, Trait.PLAYFUL)) value *= 1.10D;
        return Mth.clamp(value, 0.72D, 1.65D);
    }

    public static double searchRadiusMultiplier(ChangedEntity mob) {
        double value = 1.0D;
        if (has(mob, Trait.CURIOUS)) value *= 1.28D;
        if (has(mob, Trait.CAUTIOUS)) value *= 0.78D;
        if (has(mob, Trait.PROTECTIVE)) value *= 0.90D;
        if (has(mob, Trait.SHOW_OFF)) value *= 1.10D;
        if (has(mob, Trait.PLAYFUL)) value *= 1.25D;
        if (has(mob, Trait.SENSITIVE)) value *= 0.88D;
        return Mth.clamp(value, 0.65D, 1.55D);
    }

    public static double searchSpeedMultiplier(ChangedEntity mob) {
        double value = 1.0D;
        if (has(mob, Trait.CAUTIOUS)) value *= 0.88D;
        if (has(mob, Trait.SHOW_OFF)) value *= 1.08D;
        if (has(mob, Trait.CALM)) value *= 0.90D;
        if (has(mob, Trait.COMPETITIVE)) value *= 1.08D;
        if (has(mob, Trait.SENSITIVE)) value *= 0.92D;
        return Mth.clamp(value, 0.75D, 1.20D);
    }

    public static double searchWaypointTimeMultiplier(ChangedEntity mob) {
        double value = 1.0D;
        if (has(mob, Trait.CAUTIOUS)) value *= 1.18D;
        if (has(mob, Trait.CALM)) value *= 1.22D;
        if (has(mob, Trait.COMPETITIVE)) value *= 0.88D;
        if (has(mob, Trait.PLAYFUL)) value *= 0.72D;
        return Mth.clamp(value, 0.65D, 1.45D);
    }

    public static double firearmEvasionCooldownMultiplier(ChangedEntity mob) {
        double value = 1.0D;
        if (has(mob, Trait.CAUTIOUS)) value *= 0.72D;
        if (has(mob, Trait.SHOW_OFF)) value *= 0.82D;
        if (has(mob, Trait.CALM)) value *= 1.28D;
        if (has(mob, Trait.PLAYFUL)) value *= 0.82D;
        if (has(mob, Trait.SENSITIVE)) value *= 0.76D;
        return Mth.clamp(value, 0.55D, 1.50D);
    }

    public static int friendlyHitLimit(ChangedEntity mob, ServerPlayer player) {
        int limit = 3;
        if (has(mob, Trait.CALM)) limit++;
        if (has(mob, Trait.PLAYFUL)) limit++;
        if (has(mob, Trait.CAUTIOUS)) limit--;
        if (has(mob, Trait.SENSITIVE)) limit--;
        if (has(mob, Trait.POLITE)) limit++;
        int familiarity = familiarity(mob, player);
        if (familiarity >= 18) limit++;
        if (familiarity <= -8) limit--;
        return Mth.clamp(limit, 2, 5);
    }

    public static double damageToleranceMultiplier(ChangedEntity mob, ServerPlayer player) {
        double value = 1.0D;
        if (has(mob, Trait.CAUTIOUS)) value *= 0.88D;
        if (has(mob, Trait.PROTECTIVE)) value *= 0.94D;
        if (has(mob, Trait.CALM)) value *= 1.32D;
        if (has(mob, Trait.COMPETITIVE)) value *= 0.90D;
        if (has(mob, Trait.PLAYFUL)) value *= 1.08D;
        if (has(mob, Trait.SENSITIVE)) value *= 0.68D;
        if (has(mob, Trait.POLITE)) value *= 1.15D;
        value *= 1.0D + Mth.clamp(familiarity(mob, player), -20, 30) * 0.01D;
        return Mth.clamp(value, 0.52D, 1.75D);
    }

    public static double activePatCooldownMultiplier(
            ChangedEntity mob,
            ServerPlayer familiarPlayer) {
        double value = 1.0D;
        if (has(mob, Trait.CURIOUS)) value *= 0.76D;
        if (has(mob, Trait.CAUTIOUS)) value *= 1.30D;
        if (has(mob, Trait.PROTECTIVE)) value *= 0.82D;
        if (has(mob, Trait.SHOW_OFF)) value *= 0.78D;
        if (has(mob, Trait.CALM)) value *= 1.12D;
        if (has(mob, Trait.COMPETITIVE)) value *= 0.90D;
        if (has(mob, Trait.PLAYFUL)) value *= 0.58D;
        if (has(mob, Trait.SENSITIVE)) value *= 1.26D;
        if (has(mob, Trait.POLITE)) value *= 0.84D;
        if (CreatureSocialProfile.isJuvenile(mob)) value *= 1.25D;
        if (familiarPlayer != null) {
            value *= 1.0D - Math.min(0.25D,
                    Math.max(0, familiarity(mob, familiarPlayer)) * 0.01D);
        }
        return Mth.clamp(value, 0.62D, 1.70D);
    }

    public static void rememberEncounter(ChangedEntity mob, ServerPlayer player) {
        if (!friendshipEnabled(mob)) {
            return;
        }
        CompoundTag memory = memory(mob, player, true);
        long now = mob.level().getGameTime();
        if (!memory.contains(LAST_COUNTED_ENCOUNTER)
                || now - memory.getLong(LAST_COUNTED_ENCOUNTER) >= ENCOUNTER_INTERVAL) {
            int oldPositive = legacyPositive(memory);
            memory.putInt(ENCOUNTERS, Math.min(100, memory.getInt(ENCOUNTERS) + 1));
            memory.putLong(LAST_COUNTED_ENCOUNTER, now);
            if (!balanced()) grantGain(mob, player, memory, legacyPositive(memory) - oldPositive);
        }
        touchMemory(mob, player, memory, now);
    }

    public static int rememberPatReceived(ChangedEntity mob, ServerPlayer player) {
        if (!friendshipEnabled(mob)) {
            return 0;
        }
        CompoundTag memory = memory(mob, player, true);
        int oldPositive = legacyPositive(memory);
        memory.putInt(PATS_RECEIVED, Math.min(100, memory.getInt(PATS_RECEIVED) + 1));
        int gain = rewardCare(mob, player, balanced() ? 2 : legacyPositive(memory) - oldPositive);
        touchMemory(mob, player, memory, mob.level().getGameTime());
        return gain;
    }

    public static void rememberPatGiven(ChangedEntity mob, ServerPlayer player) {
        if (!friendshipEnabled(mob)) {
            return;
        }
        CompoundTag memory = memory(mob, player, true);
        int oldPositive = legacyPositive(memory);
        memory.putInt(PATS_GIVEN, Math.min(100, memory.getInt(PATS_GIVEN) + 1));
        if (!balanced()) grantGain(mob, player, memory, legacyPositive(memory) - oldPositive);
        touchMemory(mob, player, memory, mob.level().getGameTime());
    }

    public static int rememberGiftReceived(
            ChangedEntity mob,
            ServerPlayer player,
            int favor) {
        if (!friendshipEnabled(mob) || favor <= 0) {
            return 0;
        }
        CompoundTag memory = memory(mob, player, true);
        int oldPositive = legacyPositive(memory);
        memory.putInt(GIFT_FAVOR,
                Math.min(100, memory.getInt(GIFT_FAVOR) + favor));
        int gained = grantGain(mob, player, memory, balanced() ? favor : legacyPositive(memory) - oldPositive);
        if (balanced()) {
            memory.putLong(NEXT_GIFT, now(mob) + ChangedSynergyConfig.COMMON.giftCooldownSeconds.get() * 20L);
            memory.putInt(CARE_ALLOWANCE, ChangedSynergyConfig.COMMON.careAffectionAllowance.get());
        }
        touchMemory(mob, player, memory, mob.level().getGameTime());
        return gained;
    }

    public static long playCooldownRemaining(
            ChangedEntity mob,
            ServerPlayer player,
            long cooldownTicks) {
        if (!friendshipEnabled(mob)) {
            return 0L;
        }
        CompoundTag memory = memory(mob, player, false);
        if (memory == null || !memory.contains(LAST_PLAYED, Tag.TAG_LONG)) {
            return 0L;
        }
        long readyAt = memory.getLong(LAST_PLAYED) + Math.max(0L, cooldownTicks);
        return Math.max(0L, readyAt - mob.level().getGameTime());
    }

    public static int rememberPlayedTogether(
            ChangedEntity mob,
            ServerPlayer player) {
        if (!friendshipEnabled(mob)) {
            return 0;
        }
        CompoundTag memory = memory(mob, player, true);
        int oldPositive = legacyPositive(memory);
        memory.putInt(
                PLAYS_TOGETHER,
                Math.min(100, memory.getInt(PLAYS_TOGETHER) + 1));
        int gain = rewardCare(mob, player, balanced() ? 2 : legacyPositive(memory) - oldPositive);
        long now = mob.level().getGameTime();
        memory.putLong(LAST_PLAYED, now);
        touchMemory(mob, player, memory, now);
        SynergyAdvancements.grant(player, SynergyAdvancements.SHARED_MOMENT);
        return gain;
    }

    public static void rememberHarm(ChangedEntity mob, ServerPlayer player, float damage) {
        if (!friendshipEnabled(mob) || damage <= 0.0F) {
            return;
        }
        CompoundTag memory = memory(mob, player, true);
        int previousHarm = harmPenalty(mob, memory);
        float cap = Math.max(40.0F, mob.getMaxHealth() * 20.0F);
        memory.putFloat(HARM, Math.min(cap, memory.getFloat(HARM) + damage));
        memory.putInt(AFFECTION, Mth.clamp(familiarity(mob, memory) - harmPenalty(mob, memory) + previousHarm, -40, 60));
        touchMemory(mob, player, memory, mob.level().getGameTime());
    }

    /**
     * Remembers repeated danger rescues without letting one prolonged incident
     * or rapid suit cycling inflate concern. One point fades after three
     * Minecraft days without another recorded rescue.
     */
    public static int rememberDangerRescue(
            ChangedEntity mob,
            ServerPlayer player) {
        if (!friendshipEnabled(mob)) {
            return 0;
        }
        CompoundTag memory = memory(mob, player, true);
        long now = mob.level().getGameTime();
        int concern = decayedRescueConcern(memory, now);
        long last = memory.getLong(LAST_RESCUE_CONCERN);
        if (!memory.contains(LAST_RESCUE_CONCERN, Tag.TAG_LONG)
                || now < last
                || now - last >= RESCUE_CONCERN_INTERVAL) {
            concern = Math.min(6, concern + 1);
            memory.putInt(RESCUE_CONCERN, concern);
            memory.putLong(LAST_RESCUE_CONCERN, now);
            memory.putLong(RESCUE_CONCERN_UPDATED, now);
        }
        touchMemory(mob, player, memory, now);
        return concern;
    }

    public static int rescueConcern(
            ChangedEntity mob,
            ServerPlayer player) {
        if (!friendshipEnabled(mob)) {
            return 0;
        }
        CompoundTag memory = memory(mob, player, false);
        return memory == null ? 0
                : decayedRescueConcern(memory, mob.level().getGameTime());
    }

    private static int decayedRescueConcern(CompoundTag memory, long now) {
        int concern = Mth.clamp(memory.getInt(RESCUE_CONCERN), 0, 6);
        if (!memory.contains(RESCUE_CONCERN_UPDATED, Tag.TAG_LONG)) {
            if (memory.contains(LAST_RESCUE_CONCERN, Tag.TAG_LONG)) {
                memory.putLong(RESCUE_CONCERN_UPDATED,
                        memory.getLong(LAST_RESCUE_CONCERN));
            }
            return concern;
        }
        long last = memory.getLong(RESCUE_CONCERN_UPDATED);
        if (now < last) {
            memory.putLong(RESCUE_CONCERN_UPDATED, now);
            return concern;
        }
        long intervals = (now - last) / RESCUE_CONCERN_DECAY_INTERVAL;
        if (intervals <= 0L) {
            return concern;
        }
        concern = Math.max(0, concern - (int)Math.min(6L, intervals));
        memory.putInt(RESCUE_CONCERN, concern);
        memory.putLong(RESCUE_CONCERN_UPDATED,
                last + intervals * RESCUE_CONCERN_DECAY_INTERVAL);
        return concern;
    }

    public static int recordWitnessedKinKill(
            ChangedEntity mob,
            ServerPlayer player) {
        if (!friendshipEnabled(mob) && !LatexSocialMemory.isBonded(mob, player)) {
            return 0;
        }
        CompoundTag memory = memory(mob, player, true);
        int count = Math.min(100, memory.getInt(WITNESSED_KIN_KILLS) + 1);
        memory.putInt(WITNESSED_KIN_KILLS, count);
        touchMemory(mob, player, memory, mob.level().getGameTime());
        return count;
    }

    public static int witnessedKinKillLimit(ChangedEntity mob, ServerPlayer player) {
        return 3 + Math.max(0, familiarity(mob, player) - 40) / 10;
    }

    /** Positive values represent remembered trust; damage can push the score below zero. */
    public static int familiarity(ChangedEntity mob, ServerPlayer player) {
        if (!friendshipEnabled(mob)) {
            return 0;
        }
        CompoundTag memory = memory(mob, player, false);
        if (memory == null) {
            return 0;
        }
        return familiarity(mob, memory);
    }

    private static int familiarity(ChangedEntity mob, CompoundTag memory) {
        return Mth.clamp(memory.getInt(AFFECTION), -40, 60);
    }

    private static int legacyPositive(CompoundTag memory) {
        return Math.min(16, memory.getInt(ENCOUNTERS) * 2)
                + Math.min(30, memory.getInt(PATS_RECEIVED) * 5)
                + Math.min(20, memory.getInt(PATS_GIVEN) * 3)
                + Math.min(32, memory.getInt(GIFT_FAVOR))
                + Math.min(18, memory.getInt(PLAYS_TOGETHER) * 3);
    }

    private static int legacyFamiliarity(ChangedEntity mob, CompoundTag memory) {
        return Mth.clamp(
                legacyPositive(memory) - harmPenalty(mob, memory)
                        + memory.getInt(AFFECTION_ADJUSTMENT),
                -40,
                60);
    }

    private static int harmPenalty(ChangedEntity mob, CompoundTag memory) {
        return Math.min(50, Math.round(memory.getFloat(HARM) / Math.max(1.0F, mob.getMaxHealth()) * 12.0F));
    }

    public static boolean balanced() { return ChangedSynergyConfig.COMMON.balancedRelationships.get(); }

    public static long now(ChangedEntity mob) {
        return mob.getServer() == null ? mob.level().getGameTime() : mob.getServer().overworld().getGameTime();
    }

    public static long giftCooldownRemaining(ChangedEntity mob, ServerPlayer player) {
        CompoundTag memory = memory(mob, player, false);
        return !balanced() || memory == null ? 0 : Math.max(0, memory.getLong(NEXT_GIFT) - now(mob));
    }

    public static long careCooldownRemaining(ChangedEntity mob, ServerPlayer player) {
        CompoundTag memory = memory(mob, player, false);
        return !balanced() || memory == null ? 0 : Math.max(0, memory.getLong(NEXT_CARE) - now(mob));
    }

    /** Saved values remain inspectable even while the friendship gamerule pauses their effects. */
    public static GrowthSnapshot growthSnapshot(ChangedEntity mob, ServerPlayer player) {
        CompoundTag memory = memory(mob, player, false);
        if (memory == null) return new GrowthSnapshot(0, false, 0, 0, 0);
        return new GrowthSnapshot(familiarity(mob, memory), memory.getBoolean(RELATIONSHIP),
                careAllowance(mob, player), Math.max(0, memory.getLong(NEXT_CARE) - now(mob)),
                Math.max(0, memory.getLong(NEXT_GIFT) - now(mob)));
    }

    public record GrowthSnapshot(int affection, boolean established, int careAllowance,
                                 long careCooldownTicks, long giftCooldownTicks) {}

    /** Operator adjustments affect this pair only, preserving affection and interaction history. */
    public static void setCareCooldown(ChangedEntity mob, ServerPlayer player, int seconds) {
        setGrowthCooldown(mob, player, NEXT_CARE, seconds);
    }

    public static void setGiftCooldown(ChangedEntity mob, ServerPlayer player, int seconds) {
        setGrowthCooldown(mob, player, NEXT_GIFT, seconds);
    }

    private static void setGrowthCooldown(ChangedEntity mob, ServerPlayer player, String key, int seconds) {
        if (!friendshipEnabled(mob)) return;
        CompoundTag memory = memory(mob, player, true);
        memory.putLong(key, now(mob) + Mth.clamp(seconds, 0, 7200) * 20L);
        touchMemory(mob, player, memory, now(mob));
    }

    public static int careAllowance(ChangedEntity mob, ServerPlayer player) {
        CompoundTag memory = memory(mob, player, false);
        return memory == null ? 0 : Math.max(0, Math.min(memory.getInt(CARE_ALLOWANCE), ChangedSynergyConfig.COMMON.careAffectionAllowance.get()));
    }

    public static int setCareAllowance(ChangedEntity mob, ServerPlayer player, int points) {
        if (!friendshipEnabled(mob)) return 0;
        CompoundTag memory = memory(mob, player, true);
        int actual = Mth.clamp(points, 0, ChangedSynergyConfig.COMMON.careAffectionAllowance.get());
        memory.putInt(CARE_ALLOWANCE, actual);
        touchMemory(mob, player, memory, now(mob));
        return actual;
    }

    public static void recordTokenGift(ChangedEntity mob, ServerPlayer player) {
        CompoundTag memory = memory(mob, player, true);
        memory.putLong(NEXT_GIFT, now(mob) + ChangedSynergyConfig.COMMON.giftCooldownSeconds.get() * 20L);
        memory.putInt(CARE_ALLOWANCE, ChangedSynergyConfig.COMMON.careAffectionAllowance.get());
    }

    public static boolean recognizesBond(ChangedEntity mob, ServerPlayer player) {
        CompoundTag memory = memory(mob, player, false);
        return memory != null && memory.getBoolean(BOND_RECOGNIZED);
    }

    public static void recognizeBond(ChangedEntity mob, UUID player) {
        if (CreatureSocialProfile.allowsPersonalRelationship(mob))
            memory(mob, player, true).putBoolean(BOND_RECOGNIZED, true);
    }

    /** Returns the actual award. Failed attempts never advance the cooldown or refill a budget. */
    public static int rewardCare(ChangedEntity mob, ServerPlayer player, int amount) {
        if (!friendshipEnabled(mob) || amount <= 0
                || net.parkabird.changedsynergy.compat.TrueTransfurCompat.isInstinctShell(player)) return 0;
        CompoundTag memory = memory(mob, player, true);
        if (!balanced()) return grantGain(mob, player, memory, amount);
        if (memory.getLong(NEXT_CARE) > now(mob)) return 0;
        boolean related = memory.getBoolean(RELATIONSHIP);
        int cap = related ? 60 : ChangedSynergyConfig.COMMON.strangerAffectionLimit.get();
        int allowed = Math.min(amount, cap - familiarity(mob, memory));
        if (related) {
            memory.putInt(CARE_ALLOWANCE, Math.min(memory.getInt(CARE_ALLOWANCE), ChangedSynergyConfig.COMMON.careAffectionAllowance.get()));
            allowed = Math.min(allowed, memory.getInt(CARE_ALLOWANCE));
        }
        if (allowed <= 0) return 0;
        int gained = grantGain(mob, player, memory, allowed);
        // A faction multiplier can yield a fractional reward; it must also be throttled.
        memory.putLong(NEXT_CARE, now(mob) + ChangedSynergyConfig.COMMON.careAffectionCooldownSeconds.get() * 20L);
        if (related) memory.putInt(CARE_ALLOWANCE, Math.max(0, memory.getInt(CARE_ALLOWANCE) - gained));
        touchMemory(mob, player, memory, now(mob));
        return gained;
    }

    private static int grantGain(ChangedEntity mob, ServerPlayer player, CompoundTag memory, int amount) {
        if (amount <= 0) return 0;
        int scaledUnits = amount
                        * FactionReputation.positiveInteractionPercent(mob, player)
                + memory.getInt(POSITIVE_GAIN_REMAINDER);
        int granted = scaledUnits / 100;
        memory.putInt(POSITIVE_GAIN_REMAINDER, scaledUnits % 100);
        if (granted <= 0) {
            return 0;
        }
        int before = familiarity(mob, memory);
        memory.putInt(AFFECTION, Mth.clamp(before + granted, -40, 60));
        return familiarity(mob, memory) - before;
    }

    /** Administrative hook that preserves the underlying interaction history. */
    public static int setFamiliarity(
            ChangedEntity mob,
            ServerPlayer player,
            int value) {
        if (!friendshipEnabled(mob)) {
            return 0;
        }
        int target = Mth.clamp(value, -40, 60);
        CompoundTag memory = memory(mob, player, true);
        memory.putInt(AFFECTION, target);
        touchMemory(mob, player, memory, mob.level().getGameTime());
        return familiarity(mob, player);
    }

    public static int adjustFamiliarity(
            ChangedEntity mob,
            ServerPlayer player,
            int amount) {
        return setFamiliarity(mob, player, familiarity(mob, player) + amount);
    }

    /** Applies a direct peaceful-interaction gain using the faction trust multiplier. */
    public static int adjustFamiliarityFromInteraction(
            ChangedEntity mob,
            ServerPlayer player,
            int amount) {
        if (amount <= 0 || !friendshipEnabled(mob)) {
            return adjustFamiliarity(mob, player, amount);
        }
        rewardCare(mob, player, balanced() ? 2 : amount);
        return familiarity(mob, player);
    }

    public static boolean forgetRelationship(
            ChangedEntity mob,
            ServerPlayer player) {
        if (LatexSocialMemory.isBonded(mob, player)
                || LatexSocialMemory.isPetOwner(mob, player)) {
            return false;
        }
        boolean existed = forgetRelationship(mob, player.getUUID());
        PlayerRelationshipSettings.forgetContact(player, mob.getUUID());
        return existed;
    }

    /** Clears creature-side memory when a roster entry is removed while its chunk is unloaded. */
    public static boolean forgetRelationship(ChangedEntity mob, UUID playerId) {
        if (LatexSocialMemory.bondedPlayerUuids(mob).contains(playerId)
                || LatexSocialMemory.petOwnerUuid(mob).filter(playerId::equals).isPresent()) {
            return false;
        }
        CompoundTag memories = memories(mob);
        boolean existed = memories.contains(playerId.toString(), Tag.TAG_COMPOUND);
        memories.remove(playerId.toString());
        CompoundTag personality = data(mob);
        if (personality.hasUUID(SOCIAL_PARTNER)
                && playerId.equals(personality.getUUID(SOCIAL_PARTNER))) {
            personality.remove(SOCIAL_PARTNER);
        }
        return existed;
    }

    public static boolean remembersFondly(ChangedEntity mob, ServerPlayer player) {
        return friendshipEnabled(mob) && familiarity(mob, player) >= 6;
    }

    public static MemorySummary memorySummary(
            ChangedEntity mob,
            ServerPlayer player) {
        if (!friendshipEnabled(mob)) {
            return new MemorySummary(0, 0, 0);
        }
        CompoundTag memory = memory(mob, player, false);
        if (memory == null) {
            return new MemorySummary(0, 0, 0);
        }
        return new MemorySummary(
                memory.getInt(ENCOUNTERS),
                memory.getInt(PATS_RECEIVED) + memory.getInt(PATS_GIVEN),
                memory.getInt(PLAYS_TOGETHER));
    }

    /**
     * Personal trust must be built over several peaceful contacts. Traits alter
     * the amount of reassurance an individual needs, but no ordinary creature
     * can establish a relationship from one player pat.
     */
    public static int relationshipThreshold(ChangedEntity mob) {
        if (balanced()) return ChangedSynergyConfig.COMMON.strangerAffectionLimit.get();
        int threshold = 15;
        if (has(mob, Trait.CURIOUS)) threshold--;
        if (has(mob, Trait.PLAYFUL)) threshold--;
        if (has(mob, Trait.POLITE)) threshold--;
        if (has(mob, Trait.CAUTIOUS)) threshold += 2;
        if (has(mob, Trait.SENSITIVE)) threshold += 2;
        if (CreatureSocialProfile.isJuvenile(mob)) threshold--;
        return Mth.clamp(threshold, 12, 20);
    }

    /**
     * Advances an eligible relationship once remembered trust reaches the
     * creature's stable threshold. Existing relationships are never rerolled.
     */
    public static RelationshipProgress advanceRelationship(
            ChangedEntity mob,
            ServerPlayer player) {
        if (!friendshipEnabled(mob)
                || !CreatureSocialProfile.allowsPersonalRelationship(mob)) {
            return RelationshipProgress.INELIGIBLE;
        }
        if (hasEstablishedRelationship(mob, player)) {
            return RelationshipProgress.EXISTING;
        }
        if (balanced()) return RelationshipProgress.BUILDING;
        if (familiarity(mob, player) < relationshipThreshold(mob)) {
            return RelationshipProgress.BUILDING;
        }
        return establishRelationship(mob, player)
                ? RelationshipProgress.ESTABLISHED
                : RelationshipProgress.EXISTING;
    }

    /**
     * Turns a successful peaceful contact into a lasting personal
     * relationship. Returns true only for the first establishment.
     */
    public static boolean establishRelationship(
            ChangedEntity mob,
            ServerPlayer player) {
        return establishRelationship(mob,player,true);
    }

    /** Household introductions discover residents without the normal encounter reward. */
    public static void introduceCampMember(ChangedEntity mob,ServerPlayer player) {
        if(!friendshipEnabled(mob)||!CreatureSocialProfile.allowsPersonalRelationship(mob))return;
        var memory=memory(mob,player,true);
        if(memory.getBoolean("CampIntroduced"))return;
        establishRelationship(mob,player,false);
        adjustFamiliarity(mob,player,1);
        memory.putBoolean("CampIntroduced",true);
        PlayerRelationshipSettings.rememberContact(player,mob,LatexSocialMemory.isBonded(mob,player));
    }

    private static boolean establishRelationship(ChangedEntity mob,ServerPlayer player,boolean rewardStanding) {
        if (!friendshipEnabled(mob)
                || !CreatureSocialProfile.allowsPersonalRelationship(mob)) {
            return false;
        }
        CompoundTag memory = memory(mob, player, true);
        boolean first = !memory.getBoolean(RELATIONSHIP);
        memory.putBoolean(RELATIONSHIP, true);
        if (!memory.contains(RELATIONSHIP_SINCE, Tag.TAG_LONG)) {
            memory.putLong(RELATIONSHIP_SINCE, mob.level().getGameTime());
        }
        if (first) {
            SynergyAdvancements.grant(
                    player, SynergyAdvancements.FIRST_CONTACT);
        }
        touchMemory(mob, player, memory, mob.level().getGameTime());
        if (ChangedSynergyGameRules.enabled(
                mob.level(), ChangedSynergyGameRules.CREATURE_LIFE)) {
            mob.setPersistenceRequired();
        }
        CreatureIdentity.ensure(mob);
        PlayerRelationshipSettings.rememberContact(
                player, mob, LatexSocialMemory.isBonded(mob, player));
        if (first && rewardStanding) {
            FactionReputation.adjustFromInteraction(mob, player, 12);
        }
        return first;
    }

    /** Native taming is already an introduction; it does not earn its way through care or gifts. */
    public static void reconcileNativePetRelationship(ChangedEntity mob) {
        if (!(mob.level() instanceof ServerLevel level)
                || mob.getUnderlyingPlayer() != null
                || !friendshipEnabled(mob)
                || !(mob instanceof TamableLatexEntity pet)
                || !pet.isTame() || pet.getOwnerUUID() == null) {
            return;
        }
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(pet.getOwnerUUID());
        if (owner == null
                || net.parkabird.changedsynergy.compat.TrueTransfurCompat.isInstinctShell(owner)
                    && net.parkabird.changedsynergy.compat.TrueTransfurCompat.interactionBody(owner) == owner) {
            return;
        }
        CompoundTag memory = memory(mob, owner, true);
        if (memory.getBoolean(NATIVE_PET_RECOGNIZED)) return;
        // Saved per real owner, so reloads and PLAYER/INSTINCT changes cannot refill affection.
        memory.putBoolean(NATIVE_PET_RECOGNIZED, true);
        establishRelationship(mob, owner);
        setFamiliarity(mob, owner, 60);
        PlayerRelationshipSettings.rememberContact(owner, mob, LatexSocialMemory.isBonded(mob, owner));
    }

    public static boolean hasEstablishedRelationship(
            ChangedEntity mob,
            ServerPlayer player) {
        if (!friendshipEnabled(mob)
                || !CreatureSocialProfile.allowsPersonalRelationship(mob)) {
            return false;
        }
        CompoundTag memory = memory(mob, player, false);
        return memory != null && memory.getBoolean(RELATIONSHIP);
    }

    /** First confirmed voluntary transfur is a milestone, outside repeatable daily care. */
    public static int rewardVoluntaryTransfur(ChangedEntity mob, ServerPlayer player) {
        if (!hasTrustedRelationship(mob, player)) return 0;
        CompoundTag personality = data(mob);
        String rewardsKey = "VoluntaryTransfurRewards";
        if (!personality.contains(rewardsKey, Tag.TAG_COMPOUND)) personality.put(rewardsKey, new CompoundTag());
        CompoundTag rewards = personality.getCompound(rewardsKey);
        String playerId = player.getUUID().toString();
        if (rewards.getBoolean(playerId)) return 0;
        // Forgetting a relationship or pruning old memories cannot refill this milestone.
        rewards.putBoolean(playerId, true);
        CompoundTag memory = memory(mob, player, true);
        int gain = grantGain(mob, player, memory, 20);
        touchMemory(mob, player, memory, mob.level().getGameTime());
        return gain;
    }

    public static boolean hasAnyFamiliarRelationship(ChangedEntity mob) {
        for (UUID playerId : establishedRelationshipPlayerUuids(mob)) {
            CompoundTag memory = memory(mob, playerId, false);
            if (hasTrustedRelationship(mob, playerId) && familiarity(mob, memory) >= 12) return true;
        }
        return false;
    }

    public static boolean hasAnyEstablishedRelationship(ChangedEntity mob) {
        if (!friendshipEnabled(mob)
                || !CreatureSocialProfile.allowsPersonalRelationship(mob)) {
            return false;
        }
        CompoundTag memories = memories(mob);
        for (String key : memories.getAllKeys()) {
            if (memories.contains(key, Tag.TAG_COMPOUND)) {
                if (memories.getCompound(key).getBoolean(RELATIONSHIP)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Player ids whose durable relationship cards may reference this creature. */
    public static Set<UUID> establishedRelationshipPlayerUuids(
            ChangedEntity mob) {
        Set<UUID> players = new LinkedHashSet<>();
        CompoundTag memories = memories(mob);
        for (String key : memories.getAllKeys()) {
            if (!memories.contains(key, Tag.TAG_COMPOUND)
                    || !memories.getCompound(key).getBoolean(RELATIONSHIP)) {
                continue;
            }
            try {
                players.add(UUID.fromString(key));
            } catch (IllegalArgumentException ignored) {
                // Malformed legacy keys cannot identify a relationship owner.
            }
        }
        return players;
    }

    /** A relationship remains remembered while its present trust may sour. */
    public static boolean hasTrustedRelationship(
            ChangedEntity mob,
            ServerPlayer player) {
        return hasTrustedRelationship(mob, player.getUUID());
    }

    /** UUID form used to align companions even when their player is elsewhere. */
    public static boolean hasTrustedRelationship(
            ChangedEntity mob,
            UUID playerId) {
        if (!friendshipEnabled(mob)
                || !CreatureSocialProfile.allowsPersonalRelationship(mob)) {
            return false;
        }
        CompoundTag memory = memory(mob, playerId, false);
        return memory != null
                && memory.getBoolean(RELATIONSHIP)
                && familiarity(mob, memory) >= 0
                && !LatexSocialMemory.hasRelationshipBetrayal(mob, playerId);
    }

    public static RelationshipTier relationshipTier(
            ChangedEntity mob,
            ServerPlayer player) {
        if (!hasEstablishedRelationship(mob, player)) {
            return RelationshipTier.STRANGER;
        }
        int trust = familiarity(mob, player);
        if (trust < 0) {
            return RelationshipTier.STRAINED;
        }
        if (trust >= 28) {
            return RelationshipTier.CLOSE;
        }
        if (trust >= 12) {
            return RelationshipTier.FAMILIAR;
        }
        return RelationshipTier.NEW;
    }

    /** New acquaintances need time before they will leave home to follow. */
    public static boolean canFriendFollow(
            ChangedEntity mob,
            ServerPlayer player) {
        RelationshipTier tier = relationshipTier(mob, player);
        return tier == RelationshipTier.FAMILIAR
                || tier == RelationshipTier.CLOSE;
    }

    /** Familiar friends defend an invited companion; close friends act on sight. */
    public static boolean canFriendDefend(
            ChangedEntity mob,
            ServerPlayer player) {
        return canFriendFollow(mob, player);
    }

    public static double friendDefenseRange(
            ChangedEntity mob,
            ServerPlayer player) {
        return relationshipTier(mob, player) == RelationshipTier.CLOSE
                ? 24.0D : 14.0D;
    }

    public static long socialPlayCooldown(
            ChangedEntity mob,
            ServerPlayer player,
            boolean bonded) {
        return switch (relationshipTier(mob, player)) {
            case CLOSE -> bonded ? 260L : 320L;
            case FAMILIAR -> bonded ? 360L : 420L;
            case NEW, STRANGER -> bonded ? 480L : 600L;
            case STRAINED -> 900L;
        };
    }

    public static float sharedRestHealing(
            ChangedEntity mob,
            ServerPlayer player) {
        return switch (relationshipTier(mob, player)) {
            case CLOSE -> 6.0F;
            case FAMILIAR -> 4.0F;
            default -> 2.0F;
        };
    }

    public static long sharedRestCooldown(
            ChangedEntity mob,
            ServerPlayer player) {
        return switch (relationshipTier(mob, player)) {
            case CLOSE -> 400L;
            case FAMILIAR -> 600L;
            default -> 800L;
        };
    }

    /** Close bonds recover more quickly while using the protective suit state. */
    public static float bondedRecoveryFraction(
            ChangedEntity mob,
            ServerPlayer player) {
        return switch (relationshipTier(mob, player)) {
            case CLOSE -> 0.040F;
            case FAMILIAR -> 0.030F;
            default -> 0.020F;
        };
    }

    public static void setSocialFollowing(
            ChangedEntity mob,
            ServerPlayer player,
            boolean following) {
        if (following && net.parkabird.changedsynergy.npc.StoryNpcService.isNpc(mob)) return;
        CreaturePeerInteractionService.cancel(mob);
        if (!friendshipEnabled(mob)) {
            return;
        }
        CompoundTag personality = data(mob);
        if (following
                && CreatureSocialProfile.allowsSocialWheel(mob)
                && hasTrustedRelationship(mob, player)
                && canFriendFollow(mob, player)) {
            personality.putUUID(SOCIAL_PARTNER, player.getUUID());
            if (mob.getPersistentData().hasUUID("ChangedSynergyRestOwner")) SharedRestGoal.cancel(mob);
            if (!CompanionSeatingService.commandedSeat(mob)) CreatureComfortGoal.endSeatedActivity(mob);
            if (mob.isSleeping()) mob.stopSleeping();
            if (ChangedSynergyGameRules.enabled(
                    mob.level(), ChangedSynergyGameRules.CREATURE_LIFE)) {
                mob.setPersistenceRequired();
            }
        } else if (personality.hasUUID(SOCIAL_PARTNER)
                && player.getUUID().equals(personality.getUUID(SOCIAL_PARTNER))) {
            personality.remove(SOCIAL_PARTNER);
        }
    }

    /** Clears an old invitation even when its player is offline. */
    public static void clearSocialFollowing(ChangedEntity mob, UUID playerId) {
        CompoundTag personality = data(mob);
        if (personality.hasUUID(SOCIAL_PARTNER)
                && playerId.equals(personality.getUUID(SOCIAL_PARTNER))) {
            personality.remove(SOCIAL_PARTNER);
        }
    }

    public static java.util.Optional<UUID> socialPartnerUuid(ChangedEntity mob) {
        CompoundTag personality = data(mob);
        return personality.hasUUID(SOCIAL_PARTNER)
                ? java.util.Optional.of(personality.getUUID(SOCIAL_PARTNER))
                : java.util.Optional.empty();
    }

    public static boolean isSocialFollowing(
            ChangedEntity mob,
            ServerPlayer player) {
        if (!friendshipEnabled(mob)) {
            return false;
        }
        CompoundTag personality = data(mob);
        return personality.hasUUID(SOCIAL_PARTNER)
                && player.getUUID().equals(personality.getUUID(SOCIAL_PARTNER))
                && hasTrustedRelationship(mob, player)
                && canFriendFollow(mob, player);
    }

    public static ServerPlayer socialPartner(ChangedEntity mob) {
        if (!friendshipEnabled(mob)) {
            return null;
        }
        CompoundTag personality = data(mob);
        if (!personality.hasUUID(SOCIAL_PARTNER)
                || !(mob.level() instanceof ServerLevel level)) {
            return null;
        }
        ServerPlayer player = level.getServer().getPlayerList()
                .getPlayer(personality.getUUID(SOCIAL_PARTNER));
        if (player == null || player.level() != mob.level()
                || !hasTrustedRelationship(mob, player)
                || !canFriendFollow(mob, player)) {
            return null;
        }
        return player;
    }

    public static boolean hasNearbyRelationship(
            ServerPlayer player,
            double range) {
        if (!ChangedSynergyGameRules.enabled(
                        player.level(), ChangedSynergyGameRules.FRIENDSHIP_SYSTEM)
                || !(player.level() instanceof ServerLevel level)) {
            return false;
        }
        double rangeSqr = range * range;
        return !level.getEntitiesOfClass(
                        ChangedEntity.class,
                        player.getBoundingBox().inflate(range),
                        mob -> mob.isAlive()
                                && mob.distanceToSqr(player) <= rangeSqr
                                && hasTrustedRelationship(mob, player))
                .isEmpty();
    }

    private static boolean personalityEnabled(ChangedEntity mob) {
        return ChangedSynergyGameRules.enabled(
                mob.level(), ChangedSynergyGameRules.PERSONALITY_SYSTEM);
    }

    private static boolean friendshipEnabled(ChangedEntity mob) {
        return CreatureSocialProfile.allowsPersonalRelationship(mob) && ChangedSynergyGameRules.enabled(
                mob.level(), ChangedSynergyGameRules.FRIENDSHIP_SYSTEM);
    }

    private static void touchMemory(
            ChangedEntity mob,
            ServerPlayer player,
            CompoundTag memory,
            long now) {
        memory.putLong(LAST_INTERACTION, now);
        CompoundTag memories = memories(mob);
        memories.put(player.getStringUUID(), memory);
        pruneMemories(memories, player.getStringUUID());
        if (memory.getBoolean(RELATIONSHIP)) {
            SynergyAdvancements.grant(
                    player, SynergyAdvancements.FIRST_CONTACT);
            int trust = familiarity(mob, player);
            if (trust >= 12) {
                SynergyAdvancements.grant(
                        player, SynergyAdvancements.TRUSTED_FRIEND);
            }
            if (trust >= 28) {
                SynergyAdvancements.grant(
                        player, SynergyAdvancements.CLOSE_COMPANION);
            }
            if (trust < 12) {
                CompoundTag personality = data(mob);
                if (personality.hasUUID(SOCIAL_PARTNER)
                        && player.getUUID().equals(
                                personality.getUUID(SOCIAL_PARTNER))) {
                    personality.remove(SOCIAL_PARTNER);
                    mob.getNavigation().stop();
                }
            }
        }
    }

    private static void pruneMemories(CompoundTag memories, String protectedKey) {
        while (memories.getAllKeys().size() > MAX_PLAYER_MEMORIES) {
            String oldestKey = null;
            long oldestTime = Long.MAX_VALUE;
            for (String key : memories.getAllKeys()) {
                if (key.equals(protectedKey) || !memories.contains(key, Tag.TAG_COMPOUND)) {
                    continue;
                }
                CompoundTag memory = memories.getCompound(key);
                if (memory.getBoolean(RELATIONSHIP)) {
                    continue;
                }
                long time = memory.getLong(LAST_INTERACTION);
                if (time < oldestTime) {
                    oldestTime = time;
                    oldestKey = key;
                }
            }
            if (oldestKey == null) {
                return;
            }
            memories.remove(oldestKey);
        }
    }

    private static CompoundTag memory(
            ChangedEntity mob,
            ServerPlayer player,
            boolean create) {
        return memory(mob, player.getUUID(), create);
    }

    private static CompoundTag memory(
            ChangedEntity mob,
            UUID playerId,
            boolean create) {
        CompoundTag memories = memories(mob);
        String key = playerId.toString();
        if (!memories.contains(key, Tag.TAG_COMPOUND)) {
            if (!create) {
                return null;
            }
            memories.put(key, new CompoundTag());
        }
        CompoundTag memory = memories.getCompound(key);
        if (!memory.contains(AFFECTION, Tag.TAG_INT)) {
            int score = legacyFamiliarity(mob, memory);
            boolean oldBond = LatexSocialMemory.bondedPlayerUuids(mob).contains(playerId);
            if (balanced() && !memory.getBoolean(RELATIONSHIP) && !oldBond)
                score = Math.min(score, ChangedSynergyConfig.COMMON.strangerAffectionLimit.get());
            memory.putInt(AFFECTION, score);
            memory.putInt(CARE_ALLOWANCE, memory.getBoolean(RELATIONSHIP) ? ChangedSynergyConfig.COMMON.careAffectionAllowance.get() : 0);
            if (oldBond) memory.putBoolean(BOND_RECOGNIZED, true);
        }
        return memory;
    }

    private static CompoundTag memories(ChangedEntity mob) {
        if (mob.getServer() != null && net.parkabird.changedsynergy.npc.StigerTailorService.isStigerTailor(mob)) {
            return net.parkabird.changedsynergy.npc.StigerTailorService.sharedPersonalityMemories(mob.getServer(), mob);
        }
        CompoundTag personality = data(mob);
        if (!personality.contains(MEMORIES, Tag.TAG_COMPOUND)) {
            personality.put(MEMORIES, new CompoundTag());
        }
        return personality.getCompound(MEMORIES);
    }

    private static CompoundTag data(ChangedEntity mob) {
        CompoundTag persistent = mob.getPersistentData();
        if (!persistent.contains(ROOT, Tag.TAG_COMPOUND)) {
            persistent.put(ROOT, new CompoundTag());
        }
        return persistent.getCompound(ROOT);
    }

    private static int selectDominantTrait(ChangedEntity mob, int mask) {
        long seed = personalitySeed(mob) ^ 0xD1B54A32D192ED03L;
        int selected = -1;
        long strongestExpression = 0L;
        for (Trait trait : Trait.values()) {
            if (trait.behaviorOnly() || (mask & 1 << trait.ordinal()) == 0) {
                continue;
            }
            long expression = mix64(seed
                    + 0x9E3779B97F4A7C15L * (trait.ordinal() + 1L));
            if (selected < 0
                    || Long.compareUnsigned(expression, strongestExpression) > 0) {
                selected = trait.ordinal();
                strongestExpression = expression;
            }
        }
        return selected;
    }

    /**
     * Gives existing worlds the new trait without rerolling every established
     * personality. Roughly one quarter of old individuals gain it; a secondary
     * trait is replaced only when all three slots were already occupied.
     */
    private static int migratePoliteTrait(
            ChangedEntity mob,
            CompoundTag personality,
            int mask) {
        long roll = mix64(personalitySeed(mob) ^ 0xA0761D6478BD642FL);
        if (Long.remainderUnsigned(roll, 100L) >= 27L) {
            return mask;
        }

        int politeBit = 1 << Trait.POLITE.ordinal();
        if (Integer.bitCount(mask) < 3) {
            return mask | politeBit;
        }

        int dominant = personality.contains(DOMINANT_TRAIT, Tag.TAG_INT)
                ? personality.getInt(DOMINANT_TRAIT) : -1;
        int offset = (int)Long.remainderUnsigned(
                mix64(roll ^ 0xE7037ED1A0B428DBL), Trait.POLITE.ordinal());
        for (int step = 0; step < Trait.POLITE.ordinal(); step++) {
            int candidate = (offset + step) % Trait.POLITE.ordinal();
            if (candidate != dominant && (mask & 1 << candidate) != 0) {
                return mask & ~(1 << candidate) | politeBit;
            }
        }
        return mask;
    }

    private static long personalitySeed(ChangedEntity mob) {
        long typeSalt =
                String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(mob.getType())).hashCode();
        return mob.getUUID().getMostSignificantBits()
                ^ Long.rotateLeft(mob.getUUID().getLeastSignificantBits(), 23)
                ^ typeSalt * 0x9E3779B97F4A7C15L;
    }

    private static long mix64(long value) {
        value = (value ^ value >>> 30) * 0xBF58476D1CE4E5B9L;
        value = (value ^ value >>> 27) * 0x94D049BB133111EBL;
        return value ^ value >>> 31;
    }

    public enum RelationshipProgress {
        INELIGIBLE,
        BUILDING,
        ESTABLISHED,
        EXISTING
    }

    public record MemorySummary(int encounters, int pats, int plays) {
    }

    public enum RelationshipTier {
        STRANGER,
        NEW,
        FAMILIAR,
        CLOSE,
        STRAINED;

        public String translationKey() {
            return "relationship.changed_synergy."
                    + name().toLowerCase(Locale.ROOT);
        }
    }
}
