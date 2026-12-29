package net.parkabird.changedsynergy.npc;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.ltxprogrammer.changed.Changed;
import net.ltxprogrammer.changed.ability.GrabEntityAbility;
import net.ltxprogrammer.changed.ability.GrabEntityAbilityInstance;
import net.ltxprogrammer.changed.ability.IAbstractChangedEntity;
import net.ltxprogrammer.changed.data.AccessorySlots;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.LivingEntityDataExtension;
import net.ltxprogrammer.changed.entity.TransfurCause;
import net.ltxprogrammer.changed.entity.TransfurContext;
import net.ltxprogrammer.changed.entity.variant.TransfurVariant;
import net.ltxprogrammer.changed.entity.variant.TransfurVariantInstance;
import net.ltxprogrammer.changed.init.ChangedAnimationEvents;
import net.ltxprogrammer.changed.init.ChangedDamageSources;
import net.ltxprogrammer.changed.init.ChangedGameRules;
import net.ltxprogrammer.changed.init.ChangedSounds;
import net.ltxprogrammer.changed.network.packet.GrabEntityPacket;
import net.ltxprogrammer.changed.network.packet.GrabEntityPacket.GrabType;
import net.ltxprogrammer.changed.network.packet.SyncTransfurPacket;
import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.ltxprogrammer.changed.process.TransfurEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.advancement.SynergyAdvancements;
import net.parkabird.changedsynergy.ai.CreatureGrabService;
import net.parkabird.changedsynergy.ai.CreaturePersonality;
import net.parkabird.changedsynergy.ai.ForcedFatalTransfurAccess;
import net.parkabird.changedsynergy.ai.GrabAbilityTick;
import net.parkabird.changedsynergy.ai.InvoluntaryTransfurNegotiation;
import net.parkabird.changedsynergy.ai.TakeoverService;
import net.parkabird.changedsynergy.compat.ChangedAddonCompat;
import net.parkabird.changedsynergy.compat.TrueTransfurCompat;
import net.parkabird.changedsynergy.event.LatexSocialEvents;
import net.parkabird.changedsynergy.event.TransfurVisualEvents;
import net.parkabird.changedsynergy.network.ChangedSynergyNetwork;
import net.parkabird.changedsynergy.network.FriendlySocialHugSyncPacket;
import net.parkabird.changedsynergy.network.RevivalGrabAbilityPacket;

/**
 * Server-authoritative state and scripted interactions for the Stiger Hut Tailor NPC:
 * clothing orders (Route A & B), greeting history (long-time-no-see & post-fatal-absorption),
 * grab-driven transfurs (lethal absorption, player-controlled instant-release absorption,
 * friendly ambient-less takeover, willing replication), and hug-to-takeover escalation.
 */
@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID)
public final class StigerTailorService {
    public static final String PROFILE_ID = "changed_synergy:stiger_tailor";
    private static final String HIDDEN_FOR_FATAL_ABSORB = "ChangedSynergyFatalAbsorbHidden";
    public static final long LONG_TIME_NO_SEE_TICKS = 36000L; // 30 minutes / 1.5 game days
    public static final int HIGH_FAMILIARITY_THRESHOLD = 30;
    private static final int HUG_SAFE_TICKS = 100; // 5 seconds before escalating to takeover
    private static final int HUMAN_GRAB_PULSE_TICKS = 18; // aligns with normal latex grab damage pulse cadence
    private static final int HUMAN_GRAB_PULSES = 4; // 4 pulses (~3.6s) to fill tolerance cleanly
    private static final int HUMAN_GRAB_TOTAL_TICKS = HUMAN_GRAB_PULSE_TICKS * HUMAN_GRAB_PULSES;
    private static final int SECONDARY_GRAB_TICKS = 106; // aligns with AddonSecondaryGrabGoal.SECONDARY_HOLD_TICKS

    private static final Map<UUID, ActiveSequence> ACTIVE = new HashMap<>();

    private StigerTailorService() {
    }

    public record OrderDef(
            String id,
            String route,
            String resultItemId,
            String materialItemId,
            int materialCount,
            int emeraldCount) {
    }

    /** Pure rules separated for deterministic unit testing. */
    public static final class Rules {
        private Rules() {
        }

        public static String resolveGreetingNode(
                boolean seenRoot,
                boolean fatalAbsorbed,
                boolean fatalAbsorbedPending,
                long lastTalkedAt,
                long now) {
            return resolveGreetingNode(seenRoot, fatalAbsorbed, fatalAbsorbedPending, false, lastTalkedAt, now);
        }

        public static String resolveGreetingNode(
                boolean seenRoot,
                boolean fatalAbsorbed,
                boolean fatalAbsorbedPending,
                boolean hasPendingPitfallReward,
                long lastTalkedAt,
                long now) {
            if (!seenRoot) {
                return "root";
            }
            if (hasPendingPitfallReward) {
                return "return_pitfall_reward";
            }
            if (fatalAbsorbedPending) {
                return "return_long_fatal";
            }
            if (lastTalkedAt > 0L && now - lastTalkedAt >= LONG_TIME_NO_SEE_TICKS) {
                return fatalAbsorbed ? "return_long_fatal" : "return_long";
            }
            return "return";
        }

        public static boolean isHighFamiliarity(int familiarity) {
            return familiarity >= HIGH_FAMILIARITY_THRESHOLD;
        }

        public static float nextHumanGrabProgress(
                float current,
                float tolerance,
                int pulseIndex,
                int totalPulses) {
            float safeTolerance = Math.max(1.0F, tolerance);
            int safeTotal = Math.max(1, totalPulses);
            int clampedPulse = Math.max(1, Math.min(safeTotal, pulseIndex));
            float pulseStep = safeTolerance / (float) safeTotal;
            float targetFloor = safeTolerance * ((float) clampedPulse / (float) safeTotal);
            return Math.min(safeTolerance, Math.max(current + pulseStep, targetFloor));
        }
    }

    public static final List<OrderDef> ORDERS = List.of(
            // Route A: replace previously earned community / unique fashion (Synergy outfits)
            new OrderDef("forest_canopy_outfit", "A", "changed_synergy:forest_canopy_outfit", "minecraft:string", 8, 10),
            new OrderDef("desert_nomad_outfit", "A", "changed_synergy:desert_nomad_outfit", "minecraft:white_wool", 6, 10),
            new OrderDef("hyena_trailcloth_outfit", "A", "changed_synergy:hyena_trailcloth_outfit", "minecraft:leather", 6, 10),
            new OrderDef("cave_miner_outfit", "A", "changed_synergy:cave_miner_outfit", "minecraft:iron_ingot", 4, 12),
            new OrderDef("field_coat", "A", "changed_synergy:field_coat", "minecraft:leather", 6, 12),
            new OrderDef("burrow_shawl", "A", "changed_synergy:burrow_shawl", "minecraft:white_wool", 6, 8),
            new OrderDef("eagle_owl_aviator_outfit", "A", "changed_synergy:eagle_owl_aviator_outfit", "minecraft:leather", 6, 14),
            // Route B: weave non-unique everyday / facility clothing (Changed items)
            new OrderDef("lab_coat", "B", "changed:lab_coat", "minecraft:string", 6, 4),
            new OrderDef("black_tshirt", "B", "changed:black_tshirt", "minecraft:string", 4, 3),
            new OrderDef("white_tshirt", "B", "changed:white_tshirt", "minecraft:string", 4, 3),
            new OrderDef("black_pants", "B", "changed:black_pants", "minecraft:string", 5, 3),
            new OrderDef("navy_pants", "B", "changed:navy_pants", "minecraft:string", 5, 3),
            new OrderDef("tsc_vest", "B", "changed:tsc_vest", "minecraft:leather", 4, 6),
            new OrderDef("red_neck_tie", "B", "changed:red_neck_tie", "minecraft:string", 2, 2)
    );

    private static final Map<String, OrderDef> ORDERS_BY_ID = new HashMap<>();
    static {
        for (OrderDef def : ORDERS) {
            ORDERS_BY_ID.put(def.id(), def);
        }
    }

    public static boolean isStigerTailor(@Nullable ChangedEntity mob) {
        if (mob == null) {
            return false;
        }
        var profile = StoryNpcService.profile(mob);
        return profile != null && PROFILE_ID.equals(profile.id());
    }

    @Nullable
    public static OrderDef order(String id) {
        return id == null ? null : ORDERS_BY_ID.get(id);
    }

    /**
     * All Stiger Tailor NPCs across every Stiger Hut share a single world-level
     * familiarity/personality memory map so meeting any tailor keeps the same
     * relationship, pat/gift history, and cooldowns.
     */
    public static CompoundTag sharedPersonalityMemories(MinecraftServer server, ChangedEntity mob) {
        StoryNpcData store = StoryNpcData.get(server);
        CompoundTag profileTag = store.sharedProfile(PROFILE_ID);
        boolean dirty = false;
        if (!profileTag.contains("PlayerMemories", Tag.TAG_COMPOUND)) {
            profileTag.put("PlayerMemories", new CompoundTag());
            dirty = true;
        }
        CompoundTag shared = profileTag.getCompound("PlayerMemories");
        // One-time migration from legacy per-entity personality memory if present.
        CompoundTag localRoot = mob.getPersistentData().getCompound("ChangedSynergyPersonality");
        if (localRoot.contains("PlayerMemories", Tag.TAG_COMPOUND)) {
            CompoundTag local = localRoot.getCompound("PlayerMemories");
            for (String pid : local.getAllKeys()) {
                if (!local.contains(pid, Tag.TAG_COMPOUND)) {
                    continue;
                }
                CompoundTag incoming = local.getCompound(pid);
                if (!shared.contains(pid, Tag.TAG_COMPOUND)) {
                    shared.put(pid, incoming.copy());
                } else {
                    CompoundTag existing = shared.getCompound(pid);
                    if (incoming.getInt("Affection") > existing.getInt("Affection")) {
                        existing.putInt("Affection", incoming.getInt("Affection"));
                    }
                    if (incoming.getBoolean("Relationship")) {
                        existing.putBoolean("Relationship", true);
                    }
                }
            }
            localRoot.remove("PlayerMemories");
            dirty = true;
        }
        if (dirty) {
            store.setDirty();
        }
        return shared;
    }

    public static CompoundTag sharedDialogueProgress(MinecraftServer server, ChangedEntity npc, UUID playerId) {
        StoryNpcData store = StoryNpcData.get(server);
        CompoundTag profileTag = store.sharedProfile(PROFILE_ID);
        if (!profileTag.contains("Progress", Tag.TAG_COMPOUND)) {
            profileTag.put("Progress", new CompoundTag());
        }
        CompoundTag progress = profileTag.getCompound("Progress");
        String pid = playerId.toString();
        if (!progress.contains(pid, Tag.TAG_COMPOUND)) {
            // Migrate legacy per-hut progress if present on this tailor's record.
            CompoundTag record = store.records.get(StoryNpcService.key(npc));
            if (record != null && record.getCompound("Progress").contains(pid, Tag.TAG_COMPOUND)) {
                progress.put(pid, record.getCompound("Progress").getCompound(pid).copy());
                store.setDirty();
            } else {
                return new CompoundTag();
            }
        }
        return progress.getCompound(pid);
    }

    private static CompoundTag playerProgress(ChangedEntity npc, ServerPlayer player) {
        return sharedDialogueProgress(player.server, npc, player.getUUID());
    }

    private static void mutateProgress(ChangedEntity npc, ServerPlayer player, java.util.function.Consumer<CompoundTag> mutator) {
        mutateProgress(player.server, npc, player.getUUID(), mutator);
    }

    private static void mutateProgress(
            MinecraftServer server,
            ChangedEntity npc,
            UUID playerId,
            java.util.function.Consumer<CompoundTag> mutator) {
        StoryNpcData store = StoryNpcData.get(server);
        CompoundTag profileTag = store.sharedProfile(PROFILE_ID);
        if (!profileTag.contains("Progress", Tag.TAG_COMPOUND)) {
            profileTag.put("Progress", new CompoundTag());
        }
        CompoundTag progress = profileTag.getCompound("Progress");
        String pid = playerId.toString();
        if (!progress.contains(pid, Tag.TAG_COMPOUND)) {
            CompoundTag migrated = sharedDialogueProgress(server, npc, playerId);
            progress.put(pid, migrated.copy());
        }
        CompoundTag seen = progress.getCompound(pid);
        mutator.accept(seen);
        progress.put(pid, seen);
        profileTag.put("Progress", progress);
        store.setDirty();
    }

    public static String resolveEntryNode(ChangedEntity npc, ServerPlayer player) {
        CompoundTag seen = playerProgress(npc, player);
        long now = player.server.overworld().getGameTime();
        OrderDef pendingReward = order(seen.getString("PendingPitfallOrder"));
        String node = Rules.resolveGreetingNode(
                seen.getBoolean("root"),
                seen.getBoolean("FatalAbsorbed"),
                seen.getBoolean("FatalAbsorbedPending"),
                pendingReward != null,
                seen.getLong("LastTalkedAt"),
                now);
        if ("return_pitfall_reward".equals(node) && pendingReward != null) {
            Item resultItem = BuiltInRegistries.ITEM.get(ResourceLocation.parse(pendingReward.resultItemId()));
            if (resultItem != Items.AIR) {
                ItemStack reward = new ItemStack(resultItem);
                // Orders saved before the tailor kept names only have the recipient's UUID.
                String name = seen.getString("PendingPitfallName");
                reward.setHoverName(Component.literal(name.isBlank() ? player.getGameProfile().getName() : name));
                player.getInventory().placeItemBackInInventory(reward);
                player.getInventory().setChanged();
                player.inventoryMenu.broadcastChanges();
            }
            String deliveredId = pendingReward.id();
            mutateProgress(npc, player, tag -> {
                tag.putString("LastDeliveredPitfallOrder", deliveredId);
                tag.remove("PendingPitfallOrder");
                tag.remove("PendingPitfallName");
                tag.putBoolean("FatalAbsorbedPending", false);
            });
            return node;
        }
        if ("return_long_fatal".equals(node) && seen.getBoolean("FatalAbsorbedPending")) {
            mutateProgress(npc, player, tag -> tag.putBoolean("FatalAbsorbedPending", false));
        }
        return node;
    }

    public static void markTalked(ChangedEntity npc, ServerPlayer player) {
        if (!isStigerTailor(npc)) {
            return;
        }
        long now = player.server.overworld().getGameTime();
        mutateProgress(npc, player, tag -> tag.putLong("LastTalkedAt", now));
    }

    public static boolean isHighFamiliarity(ChangedEntity npc, ServerPlayer player) {
        return Rules.isHighFamiliarity(CreaturePersonality.familiarity(npc, player));
    }

    public static boolean isHardcore(ServerPlayer player) {
        return player.server.isHardcore() || player.level().getLevelData().isHardcore();
    }

    public static String selectedOrderId(ChangedEntity npc, ServerPlayer player) {
        return playerProgress(npc, player).getString("SelectedOrder");
    }

    public static String activeOrderId(ChangedEntity npc, ServerPlayer player) {
        return playerProgress(npc, player).getString("ActiveOrder");
    }

    public static boolean hasActiveOrder(ChangedEntity npc, ServerPlayer player) {
        return order(activeOrderId(npc, player)) != null;
    }

    public static boolean canDeliverActiveOrder(ChangedEntity npc, ServerPlayer player) {
        OrderDef def = order(activeOrderId(npc, player));
        return def != null && hasOrderMaterials(player.getInventory(), def);
    }

    public static boolean hasEarnedOutfit(ServerPlayer player, String orderId) {
        OrderDef def = order(orderId);
        if (player == null || def == null) {
            return false;
        }
        if (!"A".equals(def.route())) {
            return true;
        }
        String itemId = def.resultItemId();
        CompoundTag membership = CampMembershipService.membership(player);
        if (membership.getCompound("EarnedOutfitItems").getBoolean(itemId)) {
            return true;
        }
        CompoundTag claims = membership.getCompound("OutfitClaims");
        if (player.server != null && !claims.isEmpty()) {
            for (String homeKey : claims.getAllKeys()) {
                if (!claims.getBoolean(homeKey)) {
                    continue;
                }
                for (CompoundTag record : StoryNpcData.get(player.server).records.values()) {
                    if (!homeKey.equals(record.getString("HomeKey"))) {
                        continue;
                    }
                    NpcDefinitions.Profile profile = NpcDefinitions.get(record.getString("Profile"));
                    if (profile != null && profile.equipment().contains(itemId)) {
                        return true;
                    }
                }
            }
        }
        ResourceLocation parsed = ResourceLocation.tryParse(itemId);
        if (parsed == null || !BuiltInRegistries.ITEM.containsKey(parsed)) {
            return false;
        }
        Item item = BuiltInRegistries.ITEM.get(parsed);
        return player.getStats().getValue(Stats.ITEM_PICKED_UP.get(item)) > 0
                || player.getStats().getValue(Stats.ITEM_CRAFTED.get(item)) > 0
                || countItem(player.getInventory(), item) > 0
                || AccessorySlots.isWearing(player, s -> s.is(item));
    }

    public static boolean hasAnyEarnedOutfit(ServerPlayer player) {
        if (player == null) {
            return false;
        }
        for (OrderDef def : ORDERS) {
            if ("A".equals(def.route()) && hasEarnedOutfit(player, def.id())) {
                return true;
            }
        }
        return false;
    }

    public static boolean selectOrder(ChangedEntity npc, ServerPlayer player, String orderId) {
        OrderDef def = order(orderId);
        if (def == null || ("A".equals(def.route()) && !hasEarnedOutfit(player, orderId))) {
            return false;
        }
        mutateProgress(npc, player, tag -> tag.putString("SelectedOrder", orderId));
        return true;
    }

    public static boolean acceptSelectedOrder(ChangedEntity npc, ServerPlayer player) {
        String id = selectedOrderId(npc, player);
        if (order(id) == null) {
            return false;
        }
        if (!NpcRelocation.canTakeOrder(npc, player)) return false;
        mutateProgress(npc, player, tag -> tag.putString("ActiveOrder", id));
        return true;
    }

    public static boolean deliverActiveOrder(ChangedEntity npc, ServerPlayer player) {
        OrderDef def = order(activeOrderId(npc, player));
        if (def == null || !hasOrderMaterials(player.getInventory(), def)) {
            return false;
        }
        Item material = BuiltInRegistries.ITEM.get(ResourceLocation.parse(def.materialItemId()));
        Item resultItem = BuiltInRegistries.ITEM.get(ResourceLocation.parse(def.resultItemId()));
        if (material == Items.AIR || resultItem == Items.AIR) {
            return false;
        }
        consumeItem(player.getInventory(), material, def.materialCount());
        consumeItem(player.getInventory(), Items.EMERALD, def.emeraldCount());
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();

        ItemStack reward = new ItemStack(resultItem);
        player.getInventory().placeItemBackInInventory(reward);
        mutateProgress(npc, player, tag -> {
            tag.remove("ActiveOrder");
            tag.remove("SelectedOrder");
        });
        CreaturePersonality.establishRelationship(npc, player);
        CreaturePersonality.adjustFamiliarity(npc, player, 10);
        return true;
    }

    private static boolean hasOrderMaterials(Inventory inv, OrderDef def) {
        Item material = BuiltInRegistries.ITEM.get(ResourceLocation.parse(def.materialItemId()));
        if (material == Items.AIR) {
            return false;
        }
        return countItem(inv, material) >= def.materialCount()
                && countItem(inv, Items.EMERALD) >= def.emeraldCount();
    }

    private static int countItem(Inventory inv, Item target) {
        int total = 0;
        for (int i = 0; i < inv.items.size(); i++) {
            ItemStack s = inv.items.get(i);
            if (!s.isEmpty() && s.is(target)) {
                total += s.getCount();
            }
        }
        return total;
    }

    private static void consumeItem(Inventory inv, Item target, int count) {
        int remaining = count;
        for (int i = 0; i < inv.items.size() && remaining > 0; i++) {
            ItemStack s = inv.items.get(i);
            if (!s.isEmpty() && s.is(target)) {
                int take = Math.min(remaining, s.getCount());
                s.shrink(take);
                remaining -= take;
            }
        }
    }

    public static List<Component> dialogueArguments(String textKey, String choiceId, ChangedEntity npc, ServerPlayer player) {
        if (textKey.endsWith("try_on_high.0.1") || textKey.endsWith("donate_accept_high.0.1")) {
            return List.of(player.getDisplayName());
        }
        if (textKey.endsWith("pitfall_trigger_high.0.1")) {
            OrderDef def = order(selectedOrderId(npc, player));
            if (def != null) {
                Item res = BuiltInRegistries.ITEM.get(ResourceLocation.parse(def.resultItemId()));
                return List.of(new ItemStack(res).getHoverName());
            }
            return List.of(Component.empty());
        }
        if (textKey.endsWith("return_pitfall_reward.0.2")) {
            OrderDef def = order(playerProgress(npc, player).getString("LastDeliveredPitfallOrder"));
            if (def != null) {
                Item res = BuiltInRegistries.ITEM.get(ResourceLocation.parse(def.resultItemId()));
                return List.of(new ItemStack(res).getHoverName());
            }
            return List.of(Component.empty());
        }
        if (textKey.contains("order_materials") || textKey.contains("order_active")) {
            OrderDef def = order(textKey.contains("order_active")
                    ? activeOrderId(npc, player)
                    : selectedOrderId(npc, player));
            if (def == null) {
                def = order(activeOrderId(npc, player));
            }
            if (def != null) {
                Item mat = BuiltInRegistries.ITEM.get(ResourceLocation.parse(def.materialItemId()));
                Item res = BuiltInRegistries.ITEM.get(ResourceLocation.parse(def.resultItemId()));
                Component matDesc = Component.literal(def.materialCount() + "x ").append(new ItemStack(mat).getHoverName());
                Component emDesc = Component.literal(def.emeraldCount() + "x ").append(new ItemStack(Items.EMERALD).getHoverName());
                if (textKey.endsWith("order_materials.0.1") || textKey.endsWith("order_active.0.2")) {
                    return List.of(matDesc, emDesc);
                }
                if (textKey.endsWith("order_active.0.1")) {
                    return List.of(new ItemStack(res).getHoverName());
                }
            }
        }
        return List.of();
    }

    public static void recordFatalAbsorption(ChangedEntity npc, ServerPlayer player, @Nullable String pitfallRewardOrderId) {
        mutateProgress(npc, player, tag -> {
            tag.putBoolean("FatalAbsorbed", true);
            tag.putBoolean("FatalAbsorbedPending", true);
            tag.putLong("LastTalkedAt", player.server.overworld().getGameTime());
            if (pitfallRewardOrderId != null && order(pitfallRewardOrderId) != null) {
                tag.putString("PendingPitfallOrder", pitfallRewardOrderId);
                tag.putString("PendingPitfallName", player.getGameProfile().getName());
            }
        });
        // Fatal absorption with the tailor grants familiarity as requested.
        CreaturePersonality.establishRelationship(npc, player);
        CreaturePersonality.adjustFamiliarity(npc, player, 8);
    }

    // ---- Scripted Grab / Transfur / Hug Sequences ----

    public enum SequenceMode {
        FATAL_ABSORB,
        PLAYER_CONTROL_ABSORB,
        FRIENDLY_TAKEOVER,
        PUNITIVE_TAKEOVER,
        HUG_TO_TAKEOVER,
        WILLING_TRANSFUR,
        BORROW_SHAPE
    }

    private enum SequencePhase {
        HOLDING,
        FATAL_ANIMATING
    }

    private static final class ActiveSequence {
        final UUID npcId;
        final UUID playerId;
        final SequenceMode mode;
        @Nullable
        final String pitfallRewardOrderId;
        final boolean secondaryHold;
        final int holdTargetTicks;
        SequencePhase phase = SequencePhase.HOLDING;
        int ticks;
        int fatalAnimTicks;
        boolean fatalRecorded;
        boolean npcHidden;
        @Nullable
        GrabEntityAbilityInstance grab;

        ActiveSequence(
                UUID npcId,
                UUID playerId,
                SequenceMode mode,
                @Nullable String pitfallRewardOrderId,
                boolean secondaryHold,
                int holdTargetTicks,
                GrabEntityAbilityInstance grab) {
            this.npcId = npcId;
            this.playerId = playerId;
            this.mode = mode;
            this.pitfallRewardOrderId = pitfallRewardOrderId;
            this.secondaryHold = secondaryHold;
            this.holdTargetTicks = holdTargetTicks;
            this.grab = grab;
        }
    }

    public static boolean isActiveHold(@Nullable ChangedEntity npc, @Nullable LivingEntity target) {
        if (npc == null || target == null || npc.level().isClientSide()) {
            return false;
        }
        ActiveSequence seq = ACTIVE.get(target.getUUID());
        return seq != null && seq.phase == SequencePhase.HOLDING && seq.npcId.equals(npc.getUUID());
    }

    public static boolean isActiveHold(@Nullable GrabEntityAbilityInstance grab) {
        if (grab == null || grab.entity == null || !(grab.entity.getEntity() instanceof ChangedEntity npc)) {
            return false;
        }
        return isActiveHold(npc, grab.grabbedEntity);
    }

    public static boolean isLockedHold(@Nullable GrabEntityAbilityInstance grab) {
        if (!isActiveHold(grab)) {
            return false;
        }
        ActiveSequence seq = ACTIVE.get(grab.grabbedEntity.getUUID());
        return seq != null && seq.mode != SequenceMode.HUG_TO_TAKEOVER;
    }

    public static boolean isHumanTransfurHold(@Nullable Player player) {
        if (player == null) {
            return false;
        }
        ActiveSequence seq = ACTIVE.get(player.getUUID());
        return seq != null
                && seq.phase == SequencePhase.HOLDING
                && seq.mode != SequenceMode.HUG_TO_TAKEOVER
                && !seq.secondaryHold;
    }

    @SubscribeEvent
    public static void onTickPlayerTransfurProgress(TransfurEvents.TickPlayerTransfurProgressEvent event) {
        if (!event.getPlayer().level().isClientSide()
                && event.getDeltaProgress() < 0.0F
                && isHumanTransfurHold(event.getPlayer())) {
            event.setDeltaProgress(0.0F);
        }
    }

    public static boolean startSequence(ChangedEntity npc, ServerPlayer player, SequenceMode mode) {
        return startSequence(npc, player, mode, null);
    }

    public static boolean startSequence(
            ChangedEntity npc,
            ServerPlayer player,
            SequenceMode mode,
            @Nullable String pitfallRewardOrderId) {
        if (npc != null && player != null && net.parkabird.changedsynergy.ai.StructureResidentGoal.migrating(npc)) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.changed_synergy.move.travelling"), false);
            return false;
        }
        boolean subject = npc != null && AreaZeroSubject.isSubject(npc);
        boolean warped = npc != null && NetherEncounterService.isWarpedResident(npc);
        boolean allowCreative = subject || (warped && mode == SequenceMode.PLAYER_CONTROL_ABSORB);
        if (npc == null || !npc.isAlive() || player == null || !player.isAlive()
                || npc.level() != player.level() || npc.distanceToSqr(player) > 64.0D
                || player.isCreative() && !allowCreative || player.isSpectator()
                || !net.parkabird.changedsynergy.ai.PlayerControlLocks.canInteract(player)
                || TakeoverService.active(player) || TakeoverService.carrying(npc)
                || TrueTransfurCompat.isInstinctShell(player) || TrueTransfurCompat.isNonInteractive(player)
                || GrabEntityAbility.getGrabber(player) != null) {
            return false;
        }
        if ((mode == SequenceMode.FRIENDLY_TAKEOVER || mode == SequenceMode.PUNITIVE_TAKEOVER)
                && (!net.parkabird.changedsynergy.ChangedSynergyConfig.COMMON.takeoverEnabled.get()
                        || !Changed.config.server.isGrabEnabled.get())) {
            return false;
        }
        if (mode == SequenceMode.PUNITIVE_TAKEOVER && !NetherEncounterService.canStartPunitiveTakeover(npc, player)) {
            return false;
        }
        if (subject && mode != SequenceMode.BORROW_SHAPE && mode != SequenceMode.PLAYER_CONTROL_ABSORB) return false;
        if (warped && mode != SequenceMode.PLAYER_CONTROL_ABSORB && mode != SequenceMode.PUNITIVE_TAKEOVER) return false;
        if (mode == SequenceMode.PUNITIVE_TAKEOVER && !warped) return false;
        if (mode == SequenceMode.BORROW_SHAPE && (!subject || !NpcRites.canCopy(npc, player))) return false;
        if (subject && mode == SequenceMode.PLAYER_CONTROL_ABSORB && !AreaZeroSubject.canShare(npc, player)) return false;
        if (warped && mode == SequenceMode.PLAYER_CONTROL_ABSORB && !NetherEncounterService.canStartForcedSuit(npc, player)) return false;
        if (ProcessTransfur.isPlayerTransfurred(player)
                && !(subject && mode == SequenceMode.PLAYER_CONTROL_ABSORB)
                && !(warped && (mode == SequenceMode.PLAYER_CONTROL_ABSORB || mode == SequenceMode.PUNITIVE_TAKEOVER))
                && mode != SequenceMode.HUG_TO_TAKEOVER
                && mode != SequenceMode.FATAL_ABSORB) {
            return false;
        }
        cancelSequence(player.server, player.getUUID());
        GrabEntityAbilityInstance ability = CreatureGrabService.ensureAbility(npc);
        if (ability == null || ability.grabbedEntity != null) {
            ChangedSynergyMod.LOGGER.warn("StigerTailor startSequence({}) failed: grab ability unavailable (ability={}, busy={})",
                    mode, ability != null, ability != null && ability.grabbedEntity != null);
            return false;
        }
        // Always ensure both tracking clients and the grabbed player have the grab ability registered before GrabEntityPacket.
        ChangedSynergyNetwork.CHANNEL.send(
                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> npc),
                new RevivalGrabAbilityPacket(npc.getId()));
        ChangedSynergyNetwork.CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> player),
                new RevivalGrabAbilityPacket(npc.getId()));

        if (player.isPassenger()) player.stopRiding();
        if (npc.isPassenger()) npc.stopRiding();
        npc.getNavigation().stop();
        npc.setTarget(null);
        npc.setAggressive(false);
        CreatureGrabService.faceTargetHorizontally(npc, player);
        LatexSocialEvents.calmTowards(npc, player);

        boolean friendlyHug = mode == SequenceMode.HUG_TO_TAKEOVER;
        boolean secondaryHold = !friendlyHug && ProcessTransfur.isPlayerTransfurred(player);
        int holdTargetTicks = subject ? HUMAN_GRAB_TOTAL_TICKS : warped
                ? (secondaryHold ? 40 : HUMAN_GRAB_TOTAL_TICKS)
                : friendlyHug ? HUG_SAFE_TICKS
                : (secondaryHold ? SECONDARY_GRAB_TICKS : HUMAN_GRAB_TOTAL_TICKS);
        ActiveSequence sequence = new ActiveSequence(
                npc.getUUID(), player.getUUID(), mode, pitfallRewardOrderId,
                secondaryHold, holdTargetTicks, ability);
        ACTIVE.put(player.getUUID(), sequence);

        ChangedAddonCompat.applyGrabCooldown(npc, 0);
        ChangedAddonCompat.configureFriendlyGrab(ability, friendlyHug);
        ability.suited = false;
        ability.grabbedHasControl = false;
        ability.grabStrength = 1.0F;
        ability.attackDown = false;
        ability.useDown = false;
        if (!ability.grabEntity(player)) {
            ACTIVE.remove(player.getUUID());
            ChangedAddonCompat.configureFriendlyGrab(ability, false);
            ChangedSynergyMod.LOGGER.warn("StigerTailor startSequence({}) failed: grabEntity returned false for {}",
                    mode, player.getGameProfile().getName());
            return false;
        }
        ability.suited = false;
        ability.grabbedHasControl = false;
        ability.grabStrength = 1.0F;
        ability.attackDown = false;
        ability.useDown = false;
        if (player instanceof LivingEntityDataExtension ext) {
            ext.setGrabbedBy(npc);
        }
        TransfurVariantInstance.syncEntityPosRotWithEntity(player, npc);
        player.setDeltaMovement(0.0D, 0.0D, 0.0D);
        player.hurtMarked = true;

        // Positive duration enables play-hug QTE escape & upright hug pose; negative duration locks non-QTE transfur hold.
        int visualDuration = friendlyHug ? (HUG_SAFE_TICKS + 40) : -(holdTargetTicks + 40);
        FriendlySocialHugSyncPacket hugPacket = new FriendlySocialHugSyncPacket(
                npc.getId(), player.getId(), true, visualDuration);
        ChangedSynergyNetwork.CHANNEL.send(
                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> npc), hugPacket);
        ChangedSynergyNetwork.CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> player), hugPacket);

        GrabEntityPacket grabPacket = new GrabEntityPacket(npc, player, GrabType.ARMS);
        Changed.PACKET_HANDLER.send(
                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> npc), grabPacket);
        Changed.PACKET_HANDLER.send(
                PacketDistributor.PLAYER.with(() -> player), grabPacket);

        ((GrabAbilityTick) ability).changedSynergy$tickHoldIfNeeded();
        ChangedSounds.broadcastSound(npc, ChangedSounds.LATEX_GRAB_ENTITY, 0.85F, friendlyHug ? 1.12F : 1.0F);
        if (!friendlyHug && !secondaryHold) {
            // Reset Changed's transfur-decay timer (matches AssimilationBehavior.stepAssimilate) without tagging an attacker.
            player.setLastHurtByMob(null);
        }
        return true;
    }

    /** Called by ForcedFatalServerTransfurMixin the exact tick Changed's non-KeepConsciousness animation completes. */
    public static void finishForcedFatalAbsorption(ServerPlayer player) {
        if (player == null || player.server == null) {
            return;
        }
        TransfurVariantInstance<?> cur = ProcessTransfur.getPlayerTransfurVariant(player);
        if (cur instanceof ForcedFatalTransfurAccess access) {
            access.changedSynergy$setForcedFatal(false);
        }
        ActiveSequence seq = ACTIVE.remove(player.getUUID());
        if (seq == null) {
            // Orphaned forced-fatal instance after crash/relog: still commit absorption death
            // without falling back to vanilla replaceEntity() (which would spawn a duplicate Stiger).
            commitFatalAbsorptionDeath(player, null, cur);
            return;
        }
        ChangedEntity npc = findNpc(player.server, seq.npcId);
        restoreAbsorbingNpc(npc, player, seq);
        if (!seq.fatalRecorded && npc != null) {
            seq.fatalRecorded = true;
            recordFatalAbsorption(npc, player, seq.pitfallRewardOrderId);
        }
        commitFatalAbsorptionDeath(player, npc, cur);
    }

    private static void commitFatalAbsorptionDeath(
            ServerPlayer player,
            @Nullable ChangedEntity npc,
            @Nullable TransfurVariantInstance<?> cur) {
        LivingEntity killer = npc != null ? npc : (cur != null ? cur.getChangedEntity() : player);
        boolean killed = ProcessTransfur.killPlayerByAbsorption(player, killer);
        if ((!killed || !player.isDeadOrDying()) && player.isAlive() && !player.isCreative() && !player.isSpectator()) {
            // Guarantee death even if Peaceful difficulty scales entityAbsorb to 0
            // or Changed's helper zeroes health without completing the death transition.
            player.setHealth(0.0F);
            player.die(ChangedDamageSources.entityAbsorb(player.level().registryAccess(), killer));
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        for (UUID playerId : List.copyOf(ACTIVE.keySet())) {
            ActiveSequence seq = ACTIVE.get(playerId);
            if (seq == null) {
                continue;
            }
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            ChangedEntity npc = findNpc(server, seq.npcId);

            if (seq.phase == SequencePhase.FATAL_ANIMATING) {
                if (player == null || player.isCreative() || player.isSpectator()) {
                    ACTIVE.remove(playerId);
                    restoreAbsorbingNpc(npc, player, seq);
                    if (player != null) {
                        clearForcedFatalState(player, true);
                    }
                    continue;
                }
                if (!player.isAlive()) {
                    ACTIVE.remove(playerId);
                    restoreAbsorbingNpc(npc, player, seq);
                    clearForcedFatalState(player, false);
                    if (!seq.fatalRecorded && npc != null) {
                        seq.fatalRecorded = true;
                        recordFatalAbsorption(npc, player, seq.pitfallRewardOrderId);
                    }
                    continue;
                }
                if (npc != null && npc.isAlive() && npc.level() == player.level()) {
                    npc.getNavigation().stop();
                    npc.setTarget(null);
                    npc.teleportTo(player.getX(), player.getY(), player.getZ());
                    npc.setYRot(player.getYRot());
                    npc.setYHeadRot(player.getYHeadRot());
                }
                seq.fatalAnimTicks++;
                TransfurVariantInstance<?> cur = ProcessTransfur.getPlayerTransfurVariant(player);
                if (cur == null) {
                    ACTIVE.remove(playerId);
                    restoreAbsorbingNpc(npc, player, seq);
                    continue;
                }
                if (cur instanceof ForcedFatalTransfurAccess access) {
                    access.changedSynergy$setForcedFatal(true);
                }
                cur.willSurviveTransfur = false;
                if (cur.transfurProgression >= 1.0F || seq.fatalAnimTicks >= 160) {
                    finishForcedFatalAbsorption(player);
                }
                continue;
            }

            boolean subject = npc != null && AreaZeroSubject.isSubject(npc);
            boolean warped = npc != null && NetherEncounterService.isWarpedResident(npc);
            boolean allowCreative = subject || (warped && seq.mode == SequenceMode.PLAYER_CONTROL_ABSORB);
            if (player == null || !player.isAlive() || player.isCreative() && !allowCreative || player.isSpectator()
                    || npc == null || !npc.isAlive() || npc.level() != player.level()
                    || seq.grab == null || seq.grab.grabbedEntity != player) {
                ACTIVE.remove(playerId);
                if (npc != null && player != null) {
                    endFriendlyHugVisual(npc, player);
                    releaseArmsGrab(npc, player, seq.grab);
                    if (seq.mode != SequenceMode.HUG_TO_TAKEOVER && player.isAlive() && !ProcessTransfur.isPlayerTransfurred(player)) {
                        ProcessTransfur.setPlayerTransfurProgress(player, 0.0F);
                    }
                } else if (player != null) {
                    if (player instanceof LivingEntityDataExtension ext
                            && ext.getGrabbedBy() != null
                            && seq.npcId.equals(ext.getGrabbedBy().getUUID())) {
                        ext.setGrabbedBy(null);
                    }
                    if (seq.mode != SequenceMode.HUG_TO_TAKEOVER && player.isAlive() && !ProcessTransfur.isPlayerTransfurred(player)) {
                        ProcessTransfur.setPlayerTransfurProgress(player, 0.0F);
                    }
                }
                continue;
            }

            seq.ticks++;
            npc.getNavigation().stop();
            npc.setTarget(null);
            npc.setAggressive(false);
            CreatureGrabService.stabilizeHoldLook(npc);
            seq.grab.attackDown = false;
            seq.grab.useDown = false;
            seq.grab.suited = false;
            seq.grab.grabbedHasControl = false;
            if (seq.mode != SequenceMode.HUG_TO_TAKEOVER) {
                seq.grab.grabStrength = 1.0F;
            }
            ((GrabAbilityTick) seq.grab).changedSynergy$tickHoldIfNeeded();

            if (seq.mode == SequenceMode.HUG_TO_TAKEOVER) {
                if (seq.ticks >= HUG_SAFE_TICKS) {
                    // Player stayed in the hug without struggling free -> escalate to friendly takeover if human!
                    ACTIVE.remove(playerId);
                    ChangedAddonCompat.configureFriendlyGrab(seq.grab, false);
                    endFriendlyHugVisual(npc, player);
                    if (!ProcessTransfur.isPlayerTransfurred(player)
                            && TakeoverService.beginNpcFriendlyTakeover(npc, player, true)) {
                        player.displayClientMessage(Component.translatable(
                                "message.changed_synergy.stiger.hug_escalate"), false);
                    } else {
                        releaseArmsGrab(npc, player, seq.grab);
                    }
                }
                continue;
            }

            if (subject) {
                // Consent holds have no attack pulses or orange damage flash.
                if (seq.ticks >= seq.holdTargetTicks) completeSequence(npc, player, seq);
                continue;
            }

            if (seq.secondaryHold) {
                // Already-transfurred player: align with secondary transfur hold pacing (106 ticks, no transfur hurt pulses).
                if (seq.ticks >= seq.holdTargetTicks) {
                    completeSequence(npc, player, seq);
                }
                continue;
            }

            // Human player: keep Changed's decay timer fresh every tick, advance monotonically, and stamp visual color right before setting progress.
            player.setLastHurtByMob(null);
            if (seq.ticks % HUMAN_GRAB_PULSE_TICKS == 0) {
                TransfurVariant<?> variant = npc.getSelfVariant();
                float tolerance = (float) Math.max(1.0D, ProcessTransfur.getEntityTransfurTolerance(player));
                int pulseIndex = Math.min(HUMAN_GRAB_PULSES, seq.ticks / HUMAN_GRAB_PULSE_TICKS);
                float current = ProcessTransfur.getPlayerTransfurProgress(player);
                float next = Rules.nextHumanGrabProgress(current, tolerance, pulseIndex, HUMAN_GRAB_PULSES);
                if (variant != null) {
                    TransfurVisualEvents.applyVisual(player, npc, variant);
                }
                ProcessTransfur.setPlayerTransfurProgress(player, next);
                ChangedSounds.broadcastSound(npc, ChangedSounds.TRANSFUR_HURT, 0.85F, 1.0F);
                player.level().broadcastEntityEvent(player, (byte) 2);
                if (next >= tolerance - 0.001F || seq.ticks >= seq.holdTargetTicks) {
                    completeSequence(npc, player, seq);
                }
            }
        }
    }

    private static void completeSequence(ChangedEntity npc, ServerPlayer player, ActiveSequence seq) {
        switch (seq.mode) {
            case FATAL_ABSORB -> {
                endFriendlyHugVisual(npc, player);
                releaseArmsGrab(npc, player, seq.grab);
                ProcessTransfur.setPlayerTransfurProgress(player, 0.0F);
                InvoluntaryTransfurNegotiation.abandonForSecondaryTransfur(player);
                TransfurVariant<?> variant = npc.getSelfVariant();
                if (variant != null) {
                    TransfurContext ctx = TransfurContext.npcLatexHazard(npc, TransfurCause.GRAB_ABSORB);
                    boolean animate = player.level().getGameRules().getBoolean(ChangedGameRules.RULE_DO_TRANSFUR_ANIMATION);
                    float startProg = animate ? 0.0F : 1.0F;
                    TransfurVariantInstance<?> instance = ProcessTransfur.setPlayerTransfurVariant(
                            player, variant, ctx, startProg);
                    if (instance != null) {
                        // True non-KeepConsciousness Absorption: merge Stiger into the cutscene so only one Stiger exists,
                        // enforce forcedFatal on both server & client, and detach Stiger in place when player dies at 1.0.
                        instance.transfurContext = ctx;
                        if (instance instanceof ForcedFatalTransfurAccess access) {
                            access.changedSynergy$setForcedFatal(true);
                        }
                        instance.willSurviveTransfur = false;
                        instance.setTemporaryForSuit(false);
                        instance.transfurProgressionO = startProg;
                        instance.transfurProgression = startProg;
                        IAbstractChangedEntity transformedPlayer = IAbstractChangedEntity.forPlayerWithVariant(player, instance);
                        ProcessTransfur.onNewlyTransfurred(transformedPlayer);
                        hideAbsorbingNpc(npc, player, seq);
                        Changed.PACKET_HANDLER.send(
                                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                                SyncTransfurPacket.Builder.of(player));
                        if (animate) {
                            ChangedAnimationEvents.broadcastTransfurAnimation(player, variant, ctx);
                        }
                        ChangedSounds.broadcastSound(player, variant.sound, 1.0F, 1.0F);
                        seq.phase = SequencePhase.FATAL_ANIMATING;
                        seq.grab = null;
                        seq.fatalAnimTicks = 0;
                        if (!animate) {
                            finishForcedFatalAbsorption(player);
                        }
                        return;
                    }
                }
                ACTIVE.remove(player.getUUID());
                seq.fatalRecorded = true;
                recordFatalAbsorption(npc, player, seq.pitfallRewardOrderId);
                commitFatalAbsorptionDeath(player, npc, ProcessTransfur.getPlayerTransfurVariant(player));
            }
            case BORROW_SHAPE -> {
                ACTIVE.remove(player.getUUID());
                endFriendlyHugVisual(npc, player);
                releaseArmsGrab(npc, player, seq.grab);
                if (!AreaZeroSubject.isSubject(npc) || !NpcRites.apply(npc, player, false)) {
                    AreaZeroSubject.failed(player);
                } else {
                    ProcessTransfur.setPlayerTransfurProgress(player, 0.0F);
                }
            }
            case PLAYER_CONTROL_ABSORB -> {
                ACTIVE.remove(player.getUUID());
                endFriendlyHugVisual(npc, player);
                releaseArmsGrab(npc, player, seq.grab);
                ProcessTransfur.setPlayerTransfurProgress(player, 0.0F);
                if (!InvoluntaryTransfurNegotiation.beginInstantReleaseAbsorption(npc, player)) {
                    if (AreaZeroSubject.isSubject(npc)) AreaZeroSubject.failed(player);
                    else if (NetherEncounterService.isWarpedResident(npc)) {
                        player.displayClientMessage(Component.translatable(
                                "npc.changed_synergy.inverted_crib_resident.action_unavailable"), true);
                    }
                }
            }
            case FRIENDLY_TAKEOVER -> {
                ACTIVE.remove(player.getUUID());
                endFriendlyHugVisual(npc, player);
                if (seq.grab != null) {
                    ChangedAddonCompat.configureFriendlyGrab(seq.grab, false);
                }
                ProcessTransfur.setPlayerTransfurProgress(player, 0.0F);
                if (!TakeoverService.beginNpcFriendlyTakeover(npc, player, true)) {
                    releaseArmsGrab(npc, player, seq.grab);
                }
            }
            case PUNITIVE_TAKEOVER -> {
                ACTIVE.remove(player.getUUID());
                endFriendlyHugVisual(npc, player);
                if (seq.grab != null) {
                    ChangedAddonCompat.configureFriendlyGrab(seq.grab, false);
                }
                ProcessTransfur.setPlayerTransfurProgress(player, 0.0F);
                if (!TakeoverService.beginNpcPunitiveTakeover(npc, player)) {
                    releaseArmsGrab(npc, player, seq.grab);
                    if (NetherEncounterService.isWarpedResident(npc)) {
                        player.displayClientMessage(Component.translatable(
                                "npc.changed_synergy.inverted_crib_resident.action_unavailable"), true);
                    }
                }
            }
            case WILLING_TRANSFUR -> {
                ACTIVE.remove(player.getUUID());
                endFriendlyHugVisual(npc, player);
                releaseArmsGrab(npc, player, seq.grab);
                ProcessTransfur.setPlayerTransfurProgress(player, 0.0F);
                TransfurVariant<?> variant = npc.getSelfVariant();
                if (variant != null && !ProcessTransfur.isPlayerTransfurred(player)) {
                    TransfurContext ctx = TransfurContext.npcLatexHazard(npc, TransfurCause.GRAB_REPLICATE);
                    boolean animate = player.level().getGameRules().getBoolean(ChangedGameRules.RULE_DO_TRANSFUR_ANIMATION);
                    float prog = animate ? 0.0F : 1.0F;
                    var instance = ProcessTransfur.setPlayerTransfurVariant(player, variant, ctx, prog);
                    if (instance != null) {
                        instance.willSurviveTransfur = true;
                        instance.setTemporaryForSuit(false);
                        Changed.PACKET_HANDLER.send(
                                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                                SyncTransfurPacket.Builder.of(player));
                        if (animate) {
                            ChangedAnimationEvents.broadcastTransfurAnimation(player, variant, ctx);
                        }
                        InvoluntaryTransfurNegotiation.abandonForVoluntaryBond(player);
                        CreaturePersonality.rewardVoluntaryTransfur(npc, player);
                        LatexSocialEvents.calmTowards(npc, player);
                        SynergyAdvancements.grant(player, SynergyAdvancements.VOLUNTARY_TRANSFUR);
                        ChangedSounds.broadcastSound(player, variant.sound, 1.0F, 1.0F);
                    }
                }
            }
            default -> ACTIVE.remove(player.getUUID());
        }
    }

    private static void clearForcedFatalState(ServerPlayer player, boolean restoreSurvival) {
        TransfurVariantInstance<?> cur = ProcessTransfur.getPlayerTransfurVariant(player);
        if (cur instanceof ForcedFatalTransfurAccess access) {
            access.changedSynergy$setForcedFatal(false);
        }
        if (restoreSurvival && cur != null) {
            cur.willSurviveTransfur = true;
            Changed.PACKET_HANDLER.send(
                    PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                    SyncTransfurPacket.Builder.of(player));
        }
    }

    private static void hideAbsorbingNpc(ChangedEntity npc, ServerPlayer player, ActiveSequence seq) {
        if (npc == null || seq.npcHidden) {
            return;
        }
        seq.npcHidden = true;
        npc.getPersistentData().putBoolean(HIDDEN_FOR_FATAL_ABSORB, true);
        npc.getNavigation().stop();
        npc.setTarget(null);
        npc.setAggressive(false);
        npc.setInvisible(true);
        npc.setNoAi(true);
        npc.setInvulnerable(true);
        npc.setSilent(true);
        npc.teleportTo(player.getX(), player.getY(), player.getZ());
    }

    private static void restoreAbsorbingNpc(@Nullable ChangedEntity npc, @Nullable ServerPlayer player, ActiveSequence seq) {
        if (npc == null || !seq.npcHidden) {
            return;
        }
        seq.npcHidden = false;
        restoreHiddenNpcFlags(npc);
        if (player != null && npc.level() == player.level()) {
            npc.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        }
    }

    private static void restoreHiddenNpcFlags(ChangedEntity npc) {
        npc.getPersistentData().remove(HIDDEN_FOR_FATAL_ABSORB);
        npc.setInvisible(false);
        npc.setNoAi(false);
        npc.setInvulnerable(false);
        npc.setSilent(false);
    }

    private static boolean hasActiveHiddenNpc(UUID npcId) {
        for (ActiveSequence seq : ACTIVE.values()) {
            if (seq.phase == SequencePhase.FATAL_ANIMATING && seq.npcHidden && seq.npcId.equals(npcId)) {
                return true;
            }
        }
        return false;
    }

    public static void syncTrackingHold(ChangedEntity npc, ServerPlayer observer) {
        for (ActiveSequence seq : ACTIVE.values()) {
            if (seq.phase != SequencePhase.HOLDING || !seq.npcId.equals(npc.getUUID())
                    || seq.grab == null || !(seq.grab.grabbedEntity instanceof ServerPlayer held)) {
                continue;
            }
            int remaining = Math.max(20, seq.holdTargetTicks - seq.ticks + 40);
            int visualDuration = seq.mode == SequenceMode.HUG_TO_TAKEOVER ? remaining : -remaining;
            ChangedSynergyNetwork.CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> observer),
                    new RevivalGrabAbilityPacket(npc.getId()));
            ChangedSynergyNetwork.CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> observer),
                    new FriendlySocialHugSyncPacket(npc.getId(), held.getId(), true, visualDuration));
            Changed.PACKET_HANDLER.send(
                    PacketDistributor.PLAYER.with(() -> observer),
                    new GrabEntityPacket(npc, held, GrabType.ARMS));
            return;
        }
    }

    private static void releaseArmsGrab(ChangedEntity npc, ServerPlayer player, @Nullable GrabEntityAbilityInstance ability) {
        CreatureGrabService.releaseHold(npc, player, ability, true, false);
    }

    private static void endFriendlyHugVisual(ChangedEntity npc, ServerPlayer player) {
        FriendlySocialHugSyncPacket stop = new FriendlySocialHugSyncPacket(npc.getId(), player.getId(), false, 0);
        ChangedSynergyNetwork.CHANNEL.send(
                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> npc), stop);
        ChangedSynergyNetwork.CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> player), stop);
    }

    private static void cancelSequence(MinecraftServer server, UUID playerId) {
        ActiveSequence old = ACTIVE.get(playerId);
        if (old == null) {
            return;
        }
        ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        if (old.phase == SequencePhase.FATAL_ANIMATING && player != null && player.isAlive()
                && !player.isCreative() && !player.isSpectator()) {
            finishForcedFatalAbsorption(player);
            return;
        }
        ACTIVE.remove(playerId);
        ChangedEntity npc = findNpc(server, old.npcId);
        restoreAbsorbingNpc(npc, player, old);
        if (player != null) {
            clearForcedFatalState(player, true);
        }
        if (npc != null && player != null && old.phase == SequencePhase.HOLDING) {
            endFriendlyHugVisual(npc, player);
            releaseArmsGrab(npc, player, old.grab);
            if (old.mode != SequenceMode.HUG_TO_TAKEOVER && player.isAlive() && !ProcessTransfur.isPlayerTransfurred(player)) {
                ProcessTransfur.setPlayerTransfurProgress(player, 0.0F);
            }
        }
    }

    @Nullable
    private static ChangedEntity findNpc(MinecraftServer server, UUID npcId) {
        for (ServerLevel level : server.getAllLevels()) {
            Entity e = level.getEntity(npcId);
            if (e instanceof ChangedEntity ce) {
                return ce;
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()
                || !(event.getEntity() instanceof ChangedEntity npc)
                || !npc.getPersistentData().getBoolean(HIDDEN_FOR_FATAL_ABSORB)
                || hasActiveHiddenNpc(npc.getUUID())) {
            return;
        }
        restoreHiddenNpcFlags(npc);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            NpcConversations.close(player);
            cancelSequence(player.server, player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        MinecraftServer server = event.getServer();
        for (UUID playerId : List.copyOf(ACTIVE.keySet())) {
            cancelSequence(server, playerId);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ACTIVE.clear();
    }
}
