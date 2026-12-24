package net.parkabird.changedsynergy.npc;

import javax.annotation.Nullable;
import net.ltxprogrammer.changed.Changed;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.init.ChangedSounds;
import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.parkabird.changedsynergy.ChangedSynergyConfig;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.ai.InvoluntaryTransfurNegotiation;
import net.parkabird.changedsynergy.ai.PlayerControlLocks;
import net.parkabird.changedsynergy.ai.TakeoverService;
import net.parkabird.changedsynergy.compat.TrueTransfurCompat;

/**
 * Authored state, armor, cross-NPC met tracking, and dialogue actions for the
 * Crimson Abode and Inverted Crib Nether story residents.
 */
public final class NetherEncounterService {
    public static final String CRIMSON_RESIDENT_ID = "changed_synergy:crimson_abode_resident";
    public static final String WARPED_RESIDENT_ID = "changed_synergy:inverted_crib_resident";
    public static final String CRIMSON_SPECIES = "changed_synergy:latex_crimson_cat_female";
    public static final String WARPED_SPECIES = "changed_synergy:latex_warped_fox_male";

    public static final int SCLERA_COLOR = 0x1B1B1B;
    public static final int CRIMSON_LEFT_IRIS = 0xF0B830;   // Gold
    public static final int CRIMSON_RIGHT_IRIS = 0xD9388A;  // Magenta
    public static final int WARPED_IRIS = 0xE59428;         // Amber

    public static final String MET_FLAG_PREFIX = "met_npc:";

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private NetherEncounterService() {
    }

    public static boolean isCrimsonResident(@Nullable ChangedEntity mob) {
        if (mob == null || mob.getUnderlyingPlayer() != null) return false;
        var profile = StoryNpcService.profile(mob);
        return profile != null && CRIMSON_RESIDENT_ID.equals(profile.id());
    }

    public static boolean isWarpedResident(@Nullable ChangedEntity mob) {
        if (mob == null || mob.getUnderlyingPlayer() != null) return false;
        var profile = StoryNpcService.profile(mob);
        return profile != null && WARPED_RESIDENT_ID.equals(profile.id());
    }

    public static boolean isNetherResident(@Nullable ChangedEntity mob) {
        return isCrimsonResident(mob) || isWarpedResident(mob);
    }

    public static boolean isNetherProfileId(@Nullable String profileId) {
        return CRIMSON_RESIDENT_ID.equals(profileId) || WARPED_RESIDENT_ID.equals(profileId);
    }

    public static String metFlag(String profileId) {
        return MET_FLAG_PREFIX + profileId;
    }

    public static void markMet(@Nullable NpcDefinitions.Profile profile, @Nullable ServerPlayer player) {
        if (profile == null || player == null || profile.id().isEmpty()) return;
        StoryClueService.unlock(player, metFlag(profile.id()));
    }

    public static boolean hasMet(@Nullable ServerPlayer player, String profileId) {
        if (player == null || profileId == null || profileId.isEmpty()) return false;
        if (StoryClueService.hasFlag(player, metFlag(profileId))) return true;
        var store = StoryNpcData.get(player.server);
        String pid = player.getStringUUID();
        var shared = store.sharedProfiles.getCompound(profileId).getCompound("Progress");
        if (shared.contains(pid) && !shared.getCompound(pid).isEmpty()) return true;
        for (var record : store.records.values()) {
            if (!profileId.equals(record.getString("Profile"))) continue;
            var progress = record.getCompound("Progress");
            if (progress.contains(pid) && !progress.getCompound(pid).isEmpty()) return true;
        }
        return false;
    }

    /** Clears random spawn armor (e.g. from /story spawn) and binds Crimson Host's unbreakable golden chestplate. */
    public static void applyArmor(ChangedEntity mob, NpcDefinitions.Profile profile, String key) {
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (!StoryNpcService.bound(mob.getItemBySlot(slot))) {
                mob.setItemSlot(slot, ItemStack.EMPTY);
            }
        }
        if (CRIMSON_RESIDENT_ID.equals(profile.id())) {
            ensureBoundGoldenChestplate(mob, key);
        }
    }

    public static void ensureBoundGoldenChestplate(ChangedEntity mob, String key) {
        ItemStack chest = mob.getItemBySlot(EquipmentSlot.CHEST);
        boolean valid = chest.is(Items.GOLDEN_CHESTPLATE)
                && chest.hasTag()
                && chest.getTag().getBoolean("Unbreakable")
                && (key == null || key.isEmpty() || StoryNpcService.bound(chest));
        if (valid) {
            mob.setDropChance(EquipmentSlot.CHEST, 0.0F);
            return;
        }
        chest = chest.is(Items.GOLDEN_CHESTPLATE) ? chest.copy() : new ItemStack(Items.GOLDEN_CHESTPLATE);
        chest.setDamageValue(0);
        chest.getOrCreateTag().putBoolean("Unbreakable", true);
        if (key != null && !key.isEmpty()) {
            chest.getOrCreateTag().putString(StoryNpcService.BOUND, key);
        }
        mob.setItemSlot(EquipmentSlot.CHEST, chest);
        mob.setDropChance(EquipmentSlot.CHEST, 0.0F);
    }

    public static boolean canBorrowCrimsonForm(ChangedEntity npc, ServerPlayer player) {
        return isCrimsonResident(npc)
                && NpcRites.canCopy(npc, player)
                && !InvoluntaryTransfurNegotiation.hasAbsorptionClaim(player);
    }

    public static boolean canReverseCrimsonForm(ChangedEntity npc, ServerPlayer player) {
        return isCrimsonResident(npc)
                && NpcRites.isBorrowingFrom(npc, player)
                && !InvoluntaryTransfurNegotiation.hasAbsorptionClaim(player);
    }

    public static boolean applyCrimsonBorrow(ChangedEntity npc, ServerPlayer player) {
        return canBorrowCrimsonForm(npc, player) && NpcRites.apply(npc, player, false);
    }

    public static boolean applyCrimsonReverse(ChangedEntity npc, ServerPlayer player) {
        if (!canReverseCrimsonForm(npc, player)) return false;
        NpcRites.revertReversibleForm(player);
        ChangedSounds.broadcastSound(player, ChangedSounds.LATEX_UNSUIT_ENTITY, 0.9F, 1.0F);
        return true;
    }

    public static boolean canStartForcedSuit(ChangedEntity npc, ServerPlayer player) {
        return isWarpedResident(npc)
                && !StoryNpcService.pendingTransfer(npc)
                && npc.isAlive()
                && player.isAlive()
                && !player.isSpectator()
                && PlayerControlLocks.canInteract(player)
                && !TrueTransfurCompat.isInstinctShell(player)
                && !TrueTransfurCompat.isNonInteractive(player)
                && !TakeoverService.active(player)
                && !TakeoverService.carrying(npc)
                && InvoluntaryTransfurNegotiation.canStartSharedBody(player)
                && !InvoluntaryTransfurNegotiation.isReleaseParticipant(player)
                && !ProcessTransfur.getPlayerTransfurVariantSafe(player)
                        .map(v -> v.isTemporaryFromSuit()).orElse(false)
                && (ProcessTransfur.isPlayerTransfurred(player) || NpcRites.canCopy(npc, player));
    }

    public static boolean canStartPunitiveTakeover(ChangedEntity npc, ServerPlayer player) {
        return isWarpedResident(npc)
                && !StoryNpcService.pendingTransfer(npc)
                && ChangedSynergyConfig.COMMON.takeoverEnabled.get()
                && Changed.config.server.isGrabEnabled.get()
                && npc.isAlive()
                && player.isAlive()
                && !player.isCreative()
                && !player.isSpectator()
                && PlayerControlLocks.canInteract(player)
                && !TrueTransfurCompat.isInstinctShell(player)
                && !TrueTransfurCompat.isNonInteractive(player)
                && !TakeoverService.active(player)
                && !TakeoverService.carrying(npc)
                && !InvoluntaryTransfurNegotiation.hasAbsorptionClaim(player)
                && !InvoluntaryTransfurNegotiation.isReleaseParticipant(player);
    }

    public static boolean startForcedSuit(ChangedEntity npc, ServerPlayer player) {
        boolean canStart = canStartForcedSuit(npc, player);
        boolean started = canStart
                && StigerTailorService.startSequence(npc, player, StigerTailorService.SequenceMode.PLAYER_CONTROL_ABSORB);
        if (!started) {
            ChangedSynergyMod.LOGGER.warn(
                    "Warped Hermit forced suit unavailable for {} (canStart={}, sharedBody={}, releaseParticipant={}, transfurred={}, canCopy={}, pendingTransfer={}, takeoverActive={}, carrying={})",
                    player.getGameProfile().getName(), canStart,
                    InvoluntaryTransfurNegotiation.canStartSharedBody(player),
                    InvoluntaryTransfurNegotiation.isReleaseParticipant(player),
                    ProcessTransfur.isPlayerTransfurred(player),
                    NpcRites.canCopy(npc, player),
                    StoryNpcService.pendingTransfer(npc),
                    TakeoverService.active(player),
                    TakeoverService.carrying(npc));
            player.displayClientMessage(Component.translatable(
                    "npc.changed_synergy.inverted_crib_resident.action_unavailable"), true);
        }
        return started;
    }

    public static boolean startPunitiveTakeover(ChangedEntity npc, ServerPlayer player) {
        boolean canStart = canStartPunitiveTakeover(npc, player);
        boolean started = canStart
                && StigerTailorService.startSequence(npc, player, StigerTailorService.SequenceMode.PUNITIVE_TAKEOVER);
        if (!started) {
            ChangedSynergyMod.LOGGER.warn(
                    "Warped Hermit punitive takeover unavailable for {} (canStart={}, creative={}, hasClaim={}, releaseParticipant={}, pendingTransfer={}, takeoverActive={}, carrying={})",
                    player.getGameProfile().getName(), canStart, player.isCreative(),
                    InvoluntaryTransfurNegotiation.hasAbsorptionClaim(player),
                    InvoluntaryTransfurNegotiation.isReleaseParticipant(player),
                    StoryNpcService.pendingTransfer(npc),
                    TakeoverService.active(player),
                    TakeoverService.carrying(npc));
            player.displayClientMessage(Component.translatable(
                    "npc.changed_synergy.inverted_crib_resident.action_unavailable"), true);
        }
        return started;
    }
}
