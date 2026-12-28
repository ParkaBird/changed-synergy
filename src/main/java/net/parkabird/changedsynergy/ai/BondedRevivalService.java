package net.parkabird.changedsynergy.ai;

import static net.parkabird.changedsynergy.init.ChangedSynergyTransfurVariants.canonicalFormId;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.ltxprogrammer.changed.ability.IAbstractChangedEntity;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.ai.LatexAssimilationDecision;
import net.ltxprogrammer.changed.init.ChangedEntities;
import net.ltxprogrammer.changed.init.ChangedItems;
import net.ltxprogrammer.changed.init.ChangedRegistry;
import net.ltxprogrammer.changed.item.Syringe;
import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.advancement.SynergyAdvancements;
import net.parkabird.changedsynergy.compat.TrueTransfurCompat;
import net.parkabird.changedsynergy.init.ChangedSynergyItems;

/** Saved bonded identities for material-based revival and the operator recall command. */
public final class BondedRevivalService {
    public static final String REVIVAL_ENTITY_TOKEN = "ChangedSynergyRevivalToken";
    public static final String MASK_ROOT = "ChangedSynergyBondRevival";
    private static final String TOKEN = "Token";
    private static final String OWNER = "Owner";
    private static final String BOND_NAME = "BondName";
    private static final String FORM = "Form";
    private static final String STATE_BROKEN = "broken";
    private static final String STATE_REPAIRED = "repaired";
    private static final String STATE_REBUILDING = "rebuilding";
    private static final String STATE_WRAPPED = "wrapped";
    private static final String STATE_COMPLETE = "complete";
    private static final String PENDING_ITEM = "ChangedSynergyPendingRevivalItem";

    private BondedRevivalService() {
    }

    /** Captures identity before ordinary death cleanup removes bonds and cargo. */
    public static boolean dropBrokenMask(ChangedEntity creature) {
        if (!(creature.level() instanceof ServerLevel level)
                || isProvisional(creature)) {
            return false;
        }
        Set<UUID> bonds = new LinkedHashSet<>(
                LatexSocialMemory.bondedPlayerUuids(creature));
        if (bonds.isEmpty()) {
            return false;
        }

        BondedRevivalData data = BondedRevivalData.get(level.getServer());
        if (data.hasOldEntity(creature.getUUID())) {
            return false;
        }
        UUID owner = LatexSocialMemory.petOwnerUuid(creature)
                .filter(bonds::contains)
                .orElseGet(() -> bonds.iterator().next());
        String name = creature.getDisplayName().getString();
        boolean itemRevival = creature.getType() != ChangedEntities.DARK_LATEX_WOLF_PARTIAL.get()
                && creature.getType() != net.parkabird.changedsynergy.init.ChangedSynergyEntities.PURE_WHITE_LATEX_WOLF_PARTIAL.get()
                && !LatexSocialMemory.isOrganic(creature) && creature.getSelfVariant() != null;
        String form = creature.getSelfVariant() == null ? "" : creature.getSelfVariant().getFormId().toString();
        boolean darkMask = HunterFaction.of(creature) == HunterFaction.DARK;

        // Restore any real held meal/equipment before death drops and identity capture.
        PlayerOutpostMealGoal.cleanup(creature);
        CompoundTag snapshot = creature.saveWithoutId(new CompoundTag());
        snapshot.putString("id", EntityType.getKey(creature.getType()).toString());
        sanitizeSnapshot(snapshot);

        CompoundTag record = new CompoundTag();
        record.putString("State", itemRevival ? STATE_BROKEN : "archived");
        record.putUUID("Owner", owner);
        record.putUUID("OldEntity", creature.getUUID());
        record.putString("BondName", name);
        record.putString("Form", form);
        record.putBoolean("LatexSample", !darkMask);
        record.put("Snapshot", snapshot);
        ListTag storedBonds = new ListTag();
        bonds.forEach(uuid -> storedBonds.add(StringTag.valueOf(uuid.toString())));
        record.put("Bonds", storedBonds);
        UUID token = data.create(record);

        // Command-only records do not add revival drops to organic or unsupported bodies.
        if (!itemRevival) return false;

        ItemStack mask = darkMask
                ? brokenMask(token, owner, name, form)
                : revivalSample(token, owner, name, form);
        dropRevivalItem(level, creature.position().add(0, .3, 0), mask);

        ServerPlayer onlineOwner = level.getServer().getPlayerList().getPlayer(owner);
        if (onlineOwner != null) {
            onlineOwner.sendSystemMessage(Component.translatable(
                    darkMask ? "message.changed_synergy.revival.mask_shattered"
                            : "message.changed_synergy.revival.sample_dropped", name));
        }
        return true;
    }

    public static boolean hasRevivalToken(ItemStack stack) {
        CompoundTag root = maskData(stack);
        return root != null && root.hasUUID(TOKEN);
    }

    @Nullable
    public static CompoundTag copyRevivalRoot(ItemStack stack) {
        CompoundTag root = maskData(stack);
        return root != null && root.hasUUID(TOKEN) ? root.copy() : null;
    }

    public static boolean isRevivalActive(@Nullable MinecraftServer server, @Nullable CompoundTag root) {
        if (server == null || root == null || !root.hasUUID(TOKEN)) {
            return false;
        }
        return active(BondedRevivalData.get(server).record(root.getUUID(TOKEN)));
    }

    private static boolean active(@Nullable CompoundTag record) {
        if (record == null) return false;
        String state = record.getString("State");
        return STATE_BROKEN.equals(state) || STATE_REPAIRED.equals(state);
    }

    public static boolean isRevivalActive(@Nullable MinecraftServer server, ItemStack stack) {
        return isRevivalActive(server, maskData(stack));
    }

    public static boolean isRevivalMask(ItemStack stack) {
        return hasRevivalToken(stack)
                && (stack.is(ChangedSynergyItems.BROKEN_DARK_LATEX_MASK.get())
                        || isRepairedMask(stack));
    }

    public static boolean isRepairedMask(ItemStack stack) {
        return stack.is(ChangedSynergyItems.REPAIRED_DARK_LATEX_MASK.get())
                || stack.is(ChangedItems.DARK_LATEX_MASK.get()) && hasRevivalToken(stack);
    }

    public static boolean isRevivalSample(ItemStack stack) {
        return stack.is(ChangedItems.LATEX_BASE.get()) && hasRevivalToken(stack);
    }

    public static boolean isRevivalVessel(ItemStack stack) {
        return (stack.is(ChangedItems.LATEX_SYRINGE.get())
                || stack.is(ChangedItems.LATEX_FLASK.get())) && hasRevivalToken(stack);
    }

    /** Validates the original Infuser result against the deceased individual's form. */
    public static boolean bindInfuserOutput(
            ItemStack sample, ItemStack vessel, ServerPlayer crafter) {
        if (!isRevivalSample(sample) || vessel.isEmpty()
                || !isRevivalVesselType(vessel)) {
            return false;
        }
        CompoundTag root = maskData(sample);
        UUID token = root.getUUID(TOKEN);
        CompoundTag record = BondedRevivalData.get(crafter.server).record(token);
        if (record == null || !record.getBoolean("LatexSample")
                || !STATE_BROKEN.equals(record.getString("State"))
                || !canonicalFormId(root.getString(FORM)).equals(canonicalFormId(vessel.getOrCreateTag().getString("form")))) {
            return false;
        }
        vessel.getOrCreateTag().put(MASK_ROOT, root.copy());
        return true;
    }

    private static boolean isRevivalVesselType(ItemStack stack) {
        return stack.is(ChangedItems.LATEX_SYRINGE.get())
                || stack.is(ChangedItems.LATEX_FLASK.get());
    }

    public static void prepareVesselUse(ItemStack stack, ServerPlayer player) {
        if (!isRevivalVessel(stack) || !belongsTo(stack, player)) {
            return;
        }
        CompoundTag pending = maskData(stack).copy();
        pending.putLong("Expires", player.level().getGameTime() + 200L);
        pending.putString("Vessel", stack.is(ChangedItems.LATEX_FLASK.get())
                ? "flask" : "syringe");
        player.getPersistentData().put(PENDING_ITEM, pending);
    }

    public static void onVesselTransfurCompleted(ServerPlayer player) {
        CompoundTag pending = player.getPersistentData().getCompound(PENDING_ITEM);
        if (!pending.hasUUID(TOKEN)) {
            return;
        }
        player.getPersistentData().remove(PENDING_ITEM);
        if (pending.getLong("Expires") < player.level().getGameTime()
                || !player.getUUID().equals(pending.getUUID(OWNER))) {
            return;
        }
        UUID token = pending.getUUID(TOKEN);
        var current = ProcessTransfur.getPlayerTransfurVariant(player);
        if (current == null || !canonicalFormId(pending.getString(FORM)).equals(
                current.getParent().getFormId().toString())) {
            return;
        }
        player.server.execute(() -> beginReconstruction(player, token));
    }

    /** Updates repaired masks created by an older build to the fixed display name. */
    public static void normalizeDisplayName(ItemStack stack) {
        if (isRepairedMask(stack) && hasRevivalToken(stack)) {
            Component fixed = Component.translatable(
                    "item.changed_synergy.repaired_dark_latex_mask");
            if (!fixed.equals(stack.getHoverName())) {
                stack.setHoverName(fixed);
            }
        }
    }

    /** Converts repaired masks from builds that reused Changed's base item. */
    public static ItemStack upgradeLegacyRepairedMask(ItemStack stack) {
        if (!stack.is(ChangedItems.DARK_LATEX_MASK.get()) || !hasRevivalToken(stack)) {
            return stack;
        }
        ItemStack upgraded = new ItemStack(
                ChangedSynergyItems.REPAIRED_DARK_LATEX_MASK.get(), stack.getCount());
        if (stack.hasTag()) {
            upgraded.setTag(stack.getTag().copy());
        }
        normalizeDisplayName(upgraded);
        return upgraded;
    }

    public static String bondName(ItemStack stack) {
        return bondName(maskData(stack));
    }

    public static String bondName(@Nullable CompoundTag root) {
        return root == null ? "" : root.getString(BOND_NAME);
    }

    public static Component bondSampleDescription(ItemStack stack) {
        var description = Component.literal(bondName(stack));
        CompoundTag root = maskData(stack);
        ResourceLocation form = root == null ? null : ResourceLocation.tryParse(root.getString(FORM));
        var variant = form == null ? null : ChangedRegistry.TRANSFUR_VARIANT.get().getValue(form);
        if (variant != null) {
            description.append(" (").append(variant.getEntityType().getDescription()).append(")");
        }
        return description;
    }

    public static boolean belongsTo(ItemStack stack, ServerPlayer player) {
        return belongsTo(maskData(stack), player);
    }

    public static boolean belongsTo(@Nullable CompoundTag root, ServerPlayer player) {
        return root != null
                && root.hasUUID(OWNER)
                && player.getUUID().equals(root.getUUID(OWNER));
    }

    private static boolean dropRevivalItem(ServerLevel level, Vec3 pos, ItemStack stack) {
        ItemEntity drop = new ItemEntity(level, pos.x, pos.y, pos.z, stack);
        drop.setDefaultPickUpDelay();
        drop.setUnlimitedLifetime();
        drop.setGlowingTag(true);
        return level.addFreshEntity(drop);
    }

    /** Consume a trap only after transfur and any necessary return of an unused sample. */
    public static boolean triggerTrap(ServerLevel level, BlockPos pos, LivingEntity victim,
            LatexAssimilationDecision<?> decision, @Nullable CompoundTag revival) {
        if (revival != null) {
            decision = decision.appendTransfurListener(result -> onMediaTransfurCompleted(result, revival, null));
        }
        if (!ProcessTransfur.progressTransfur(victim, decision)) return false;
        if (!(victim instanceof ServerPlayer player) || revival == null || !revival.hasUUID(TOKEN)) return true;

        // The server record owns the identity. A copied item may have stale display or owner data.
        UUID token = revival.getUUID(TOKEN);
        var record = BondedRevivalData.get(level.getServer()).record(token);
        if (!active(record) || !record.hasUUID(OWNER) || belongsTo(record, player)) return true;
        var sample = revivalSample(token, record.getUUID(OWNER), bondName(record), record.getString(FORM));
        if (!dropRevivalItem(level, Vec3.atCenterOf(pos), sample)) return false;
        player.sendSystemMessage(Component.translatable("message.changed_synergy.revival.mask_silent", bondName(record)));
        return true;
    }

    /** Returns true only for the first owner pickup of this physical mask. */
    public static boolean markOwnerPickup(ItemStack stack) {
        CompoundTag root = maskData(stack);
        if (root == null || root.getBoolean("OwnerPickupNotified")) {
            return false;
        }
        root.putBoolean("OwnerPickupNotified", true);
        return true;
    }

    /** Returns true only when this repaired mask is first worn by its owner. */
    public static boolean markWorn(ItemStack stack) {
        CompoundTag root = maskData(stack);
        if (root == null || root.getBoolean("WornNotified")) {
            return false;
        }
        root.putBoolean("WornNotified", true);
        return true;
    }

    public static ItemStack repairMask(ItemStack broken) {
        CompoundTag root = maskData(broken);
        if (root == null || !root.hasUUID(TOKEN)) {
            return ItemStack.EMPTY;
        }
        ResourceLocation form = ResourceLocation.tryParse(root.getString(FORM));
        if (form == null) {
            return ItemStack.EMPTY;
        }
        ItemStack repaired = Syringe.setPureVariant(
                new ItemStack(ChangedSynergyItems.REPAIRED_DARK_LATEX_MASK.get()), form);
        repaired.getOrCreateTag().put(MASK_ROOT, root.copy());
        repaired.setHoverName(Component.translatable(
                "item.changed_synergy.repaired_dark_latex_mask"));
        return repaired;
    }

    public static void markRepaired(ItemStack stack, ServerPlayer crafter) {
        CompoundTag root = maskData(stack);
        if (root == null || !root.hasUUID(TOKEN)) {
            return;
        }
        UUID token = root.getUUID(TOKEN);
        if (BondedRevivalData.get(crafter.server)
                .transition(token, STATE_BROKEN, STATE_REPAIRED)) {
            crafter.sendSystemMessage(Component.translatable(
                    "message.changed_synergy.revival.mask_repaired",
                    root.getString(BOND_NAME)));
        }
    }

    /** Called while the original mask is still in the head slot. */
    public static void onMaskTransfurCompleted(ServerPlayer player) {
        ItemStack worn = player.getItemBySlot(EquipmentSlot.HEAD);
        if (!isRepairedMask(worn) || !hasRevivalToken(worn)) {
            return;
        }
        CompoundTag root = maskData(worn);
        UUID token = root.getUUID(TOKEN);
        consumeTokenMasks(player, token);
        player.server.execute(() -> beginReconstruction(player, token));
    }

    private static void beginReconstruction(ServerPlayer player, UUID token) {
        BondedRevivalData data = BondedRevivalData.get(player.server);
        CompoundTag record = data.record(token);
        if (record == null || !record.hasUUID("Owner")) {
            failAfterConsumedMask(player, null, token, null, false, false);
            return;
        }
        String name = record.getString("BondName");
        boolean reusable = STATE_BROKEN.equals(record.getString("State"))
                || STATE_REPAIRED.equals(record.getString("State"));
        if (!reusable) {
            // Already revived: keep the normal same-species transfur without duplicating the bond.
            player.sendSystemMessage(Component.translatable(
                    "message.changed_synergy.revival.mask_spent", name));
            return;
        }
        if (!player.getUUID().equals(record.getUUID("Owner"))) {
            player.sendSystemMessage(Component.translatable(
                    "message.changed_synergy.revival.wrong_owner", name));
            failAfterConsumedMask(
                    player, record, token, null, false, true);
            return;
        }
        var current = ProcessTransfur.getPlayerTransfurVariant(player);
        if (!player.isAlive()
                || player.isSpectator()
                || TrueTransfurCompat.isInVoid(player)
                || current == null
                || !canonicalFormId(record.getString("Form")).equals(
                        current.getParent().getFormId().toString())) {
            player.sendSystemMessage(Component.translatable(
                    "message.changed_synergy.revival.cannot_rebuild", name));
            failAfterConsumedMask(
                    player, record, token, null, false, true);
            return;
        }
        if (!data.transitionFromEither(
                token, STATE_BROKEN, STATE_REPAIRED, STATE_REBUILDING)) {
            player.sendSystemMessage(Component.translatable(
                    "message.changed_synergy.revival.mask_spent", name));
            failAfterConsumedMask(player, record, token, null, false, false);
            return;
        }

        UUID newEntityId = UUID.randomUUID();
        data.putUuid(token, "NewEntity", newEntityId);
        record.putUUID("NewEntity", newEntityId);
        ChangedEntity revived = instantiateRevivedEntity(
                record, player.serverLevel(), newEntityId,
                player.getX(), player.getY(), player.getZ(),
                player.getYRot(), 0.0F, player.getYHeadRot(), true);
        if (revived == null) {
            failAfterConsumedMask(player, record, token, null, true, true);
            return;
        }
        revived.getPersistentData().putUUID(REVIVAL_ENTITY_TOKEN, token);
        applyMemoryDamage(revived);
        if (!player.serverLevel().addFreshEntity(revived)) {
            failAfterConsumedMask(player, record, token, revived, true, true);
            return;
        }
        if (BondedSuitService.ability(revived) == null) {
            revived.getPersistentData().putBoolean("ChangedSynergyRevivalGrabAbility", true);
            BondedSuitService.ensureGrabAbility(revived);
            net.parkabird.changedsynergy.network.ChangedSynergyNetwork.CHANNEL.send(
                    net.minecraftforge.network.PacketDistributor.TRACKING_ENTITY.with(() -> revived),
                    new net.parkabird.changedsynergy.network.RevivalGrabAbilityPacket(revived.getId()));
        }
        if (!BondedSuitService.beginRevivalSuit(revived, player, token)) {
            if (!revived.isRemoved()) {
                revived.discard();
            }
            failAfterConsumedMask(player, record, token, revived, true, true);
            return;
        }
        data.setState(token, STATE_WRAPPED);
        player.sendSystemMessage(Component.translatable(
                "message.changed_synergy.revival.body_rebuilt", name));
    }

    public static void complete(
            ChangedEntity revived, ServerPlayer owner, UUID token) {
        BondedRevivalData data = BondedRevivalData.get(owner.server);
        CompoundTag record = data.record(token);
        if (record == null
                || !STATE_WRAPPED.equals(record.getString("State"))
                || !record.hasUUID("NewEntity")
                || !revived.getUUID().equals(record.getUUID("NewEntity"))) {
            return;
        }
        finishReconstruction(revived, owner.server, token, record);
        CreaturePersonality.setFamiliarity(
                revived,
                owner,
                Math.max(36, CreaturePersonality.familiarity(revived, owner) + 20));
        owner.sendSystemMessage(Component.translatable(
                "message.changed_synergy.revival.complete",
                record.getString("BondName")));
        SynergyAdvancements.grant(owner, SynergyAdvancements.BONDED_REVIVAL);
    }

    /** Admin recall bypasses the item/wrapping ritual, but consumes the same identity record. */
    @Nullable
    public static ChangedEntity reviveImmediately(ServerPlayer owner, UUID oldEntity) {
        if (!owner.isAlive() || owner.isSpectator()) return null;
        var data = BondedRevivalData.get(owner.server);
        for (var entry : data.availableTo(owner.getUUID()).entrySet()) {
            var record = entry.getValue();
            if (!record.hasUUID("OldEntity") || !oldEntity.equals(record.getUUID("OldEntity"))) continue;
            Entity original = findEntity(owner, oldEntity);
            if (original != null && original.isAlive()) return null;
            UUID token = entry.getKey();
            String prior = record.getString("State");
            if (!data.transition(token, prior, STATE_REBUILDING)) return null;
            ChangedEntity revived = null;
            try {
                revived = instantiateRevivedEntity(
                        record, owner.serverLevel(), UUID.randomUUID(),
                        owner.getX(), owner.getY(), owner.getZ(),
                        owner.getYRot(), 0.0F, owner.getYHeadRot(), false);
                if (revived == null) {
                    data.setState(token, prior);
                    return null;
                }
                if (!owner.serverLevel().addFreshEntity(revived)) {
                    data.setState(token, prior);
                    return null;
                }
                data.putUuid(token, "NewEntity", revived.getUUID());
                finishReconstruction(revived, owner.server, token, record);
                return revived;
            } catch (RuntimeException failure) {
                if (revived != null) revived.discard();
                data.setState(token, prior);
                ChangedSynergyMod.LOGGER.warn("Could not recall bonded creature {}", oldEntity, failure);
                return null;
            }
        }
        return null;
    }

    /**
     * Unified post-transfur handler for stasis chambers, placed syringes, and worn masks.
     * - Owner player: enters the standard bonded reconstruction wrap (if not yet revived).
     * - Non-owner player: keeps normal same-species transfur without consuming the record.
     * - Non-player humanoid: replaces the freshly spawned latex creature with the revived
     *   bonded creature (if not yet revived), or leaves it as a normal creature if already revived.
     */
    public static void onMediaTransfurCompleted(
            @Nullable IAbstractChangedEntity result,
            @Nullable CompoundTag revivalRoot,
            @Nullable Consumer<ChangedEntity> onReplaced) {
        if (result == null || revivalRoot == null || !revivalRoot.hasUUID(TOKEN)) {
            return;
        }
        UUID token = revivalRoot.getUUID(TOKEN);
        Entity entity = result.getEntity();
        if (entity instanceof ServerPlayer player) {
            var record = BondedRevivalData.get(player.server).record(token);
            if (!active(record)) {
                player.sendSystemMessage(Component.translatable(
                        "message.changed_synergy.revival.mask_spent",
                        revivalRoot.getString(BOND_NAME)));
                return;
            }
            if (!belongsTo(record, player)) return;
            player.server.execute(() -> beginReconstruction(player, token));
            return;
        }
        if (entity instanceof ChangedEntity freshEntity
                && freshEntity.level() instanceof ServerLevel level) {
            completeHumanoidRevival(freshEntity, level, token, onReplaced);
        }
    }

    private static void completeHumanoidRevival(
            ChangedEntity freshEntity,
            ServerLevel level,
            UUID token,
            @Nullable Consumer<ChangedEntity> onReplaced) {
        MinecraftServer server = level.getServer();
        BondedRevivalData data = BondedRevivalData.get(server);
        CompoundTag record = data.record(token);
        if (record == null || !record.hasUUID("Owner")) {
            return;
        }
        String state = record.getString("State");
        if (!STATE_BROKEN.equals(state) && !STATE_REPAIRED.equals(state)) {
            // Already revived: leave freshEntity as a normal same-species creature.
            return;
        }
        if (!data.transitionFromEither(token, STATE_BROKEN, STATE_REPAIRED, STATE_REBUILDING)) {
            return;
        }

        UUID newEntityId = UUID.randomUUID();
        ChangedEntity revived = instantiateRevivedEntity(
                record, level, newEntityId,
                freshEntity.getX(), freshEntity.getY(), freshEntity.getZ(),
                freshEntity.getYRot(), freshEntity.getXRot(), freshEntity.getYHeadRot(), false);
        if (revived == null) {
            data.setState(token, state);
            return;
        }
        applyMemoryDamage(revived);
        if (!level.addFreshEntity(revived)) {
            data.setState(token, state);
            return;
        }

        data.putUuid(token, "NewEntity", newEntityId);
        record.putUUID("NewEntity", newEntityId);
        finishReconstruction(revived, server, token, record);

        UUID ownerId = record.getUUID("Owner");
        ServerPlayer onlineOwner = server.getPlayerList().getPlayer(ownerId);
        if (onlineOwner != null) {
            CreaturePersonality.setFamiliarity(
                    revived,
                    onlineOwner,
                    Math.max(36, CreaturePersonality.familiarity(revived, onlineOwner) + 20));
            onlineOwner.sendSystemMessage(Component.translatable(
                    "message.changed_synergy.revival.complete",
                    record.getString("BondName")));
            SynergyAdvancements.grant(onlineOwner, SynergyAdvancements.BONDED_REVIVAL);
        }

        if (!freshEntity.isRemoved()) {
            freshEntity.discard();
        }
        net.ltxprogrammer.changed.init.ChangedSounds.broadcastSound(
                revived,
                revived.getSelfVariant() != null
                        ? revived.getSelfVariant().sound
                        : net.ltxprogrammer.changed.init.ChangedSounds.TRANSFUR_BY_LATEX.getId(),
                1.0F, 1.0F);
        if (onReplaced != null) {
            onReplaced.accept(revived);
        }
    }

    @Nullable
    private static ChangedEntity instantiateRevivedEntity(
            CompoundTag record,
            ServerLevel level,
            UUID newEntityId,
            double x, double y, double z,
            float yRot, float xRot, float yHeadRot,
            boolean invulnerable) {
        CompoundTag snapshot = record.getCompound("Snapshot").copy();
        // Older revival records may still contain dropped inventory or stale suit state.
        sanitizeSnapshot(snapshot);
        snapshot.putUUID("UUID", newEntityId);
        Entity created = EntityType.create(snapshot, level).orElse(null);
        if (!(created instanceof ChangedEntity revived)) {
            return null;
        }
        revived.setUUID(newEntityId);
        revived.moveTo(x, y, z, yRot, xRot);
        revived.setYHeadRot(yHeadRot);
        revived.setHealth(revived.getMaxHealth());
        revived.removeAllEffects();
        revived.setSecondsOnFire(0);
        revived.setDeltaMovement(Vec3.ZERO);
        revived.setTarget(null);
        revived.getNavigation().stop();
        revived.setPersistenceRequired();
        revived.setInvulnerable(invulnerable);
        return revived;
    }

    private static void finishReconstruction(ChangedEntity revived, MinecraftServer server, UUID token, CompoundTag record) {
        BondedRevivalData data = BondedRevivalData.get(server);
        data.setState(token, STATE_COMPLETE);
        revived.getPersistentData().remove(REVIVAL_ENTITY_TOKEN);
        revived.setInvulnerable(false);

        UUID oldEntity = record.getUUID("OldEntity");
        CreatureMorphAliasData.get(server).record(oldEntity, revived.getUUID());
        PlayerOutpostData.get(server).replaceMember(oldEntity, revived);
        for (UUID playerId : storedBonds(record)) {
            ServerPlayer bondedPlayer = server.getPlayerList().getPlayer(playerId);
            if (bondedPlayer != null) {
                LatexSocialMemory.restorePlayerBondReference(
                        bondedPlayer, oldEntity, revived);
                data.markPlayerApplied(token, playerId);
            }
        }
        CreatureIdentity.ensure(revived);
        CreaturePersonality.ensure(revived);
        CreatureLifeMemory.ensure(revived);
        CreatureCommunityData.bind(revived);
        BondedCreatureLifecycle.track(revived);
    }

    public static void applyCompletedReferences(ServerPlayer player) {
        BondedRevivalData data = BondedRevivalData.get(player.server);
        BondedCreatureDeathData deaths = BondedCreatureDeathData.get(player.server);
        BondedCreatureReleaseData releases = BondedCreatureReleaseData.get(player.server);
        for (var entry : data.recordsWithTokens().entrySet()) {
            UUID token = entry.getKey();
            CompoundTag record = entry.getValue();
            if (STATE_COMPLETE.equals(record.getString("State"))
                    && record.hasUUID("Owner")
                    && player.getUUID().equals(record.getUUID("Owner"))) {
                SynergyAdvancements.grant(
                        player, SynergyAdvancements.BONDED_REVIVAL);
            }
            if (!STATE_COMPLETE.equals(record.getString("State"))
                    || !record.hasUUID("OldEntity")
                    || !record.hasUUID("NewEntity")
                    || !storedBonds(record).contains(player.getUUID())
                    || BondedRevivalData.isPlayerApplied(record, player.getUUID())) {
                continue;
            }
            UUID newId = record.getUUID("NewEntity");
            boolean legacyApplied = !record.contains("AppliedPlayers", Tag.TAG_LIST);
            if (legacyApplied
                    && (deaths.isDead(player.getUUID(), newId)
                            || releases.isReleased(player.getUUID(), newId))) {
                data.markPlayerApplied(token, player.getUUID());
                continue;
            }
            Entity entity = findEntity(player, newId);
            LatexSocialMemory.restorePlayerBondReference(
                    player,
                    record.getUUID("OldEntity"),
                    entity instanceof ChangedEntity changed ? changed : null,
                    newId);
            data.markPlayerApplied(token, player.getUUID());
        }
    }

    public static boolean isProvisional(ChangedEntity creature) {
        return creature.getPersistentData().hasUUID(REVIVAL_ENTITY_TOKEN);
    }

    @Nullable
    public static UUID token(ChangedEntity creature) {
        return isProvisional(creature)
                ? creature.getPersistentData().getUUID(REVIVAL_ENTITY_TOKEN)
                : null;
    }

    private static void failAfterConsumedMask(
            ServerPlayer player,
            @Nullable CompoundTag record,
            UUID token,
            @Nullable ChangedEntity provisional,
            boolean rollbackState,
            boolean returnMask) {
        BondedRevivalData data = BondedRevivalData.get(player.server);
        if (record != null && rollbackState) {
            data.setState(token, STATE_REPAIRED);
            if (record.hasUUID("NewEntity")) {
                UUID failedEntity = record.getUUID("NewEntity");
                for (UUID playerId : storedBonds(record)) {
                    ServerPlayer bondedPlayer = player.server.getPlayerList()
                            .getPlayer(playerId);
                    if (bondedPlayer != null) {
                        LatexSocialMemory.forgetMissingBond(
                                bondedPlayer, failedEntity);
                        BondedCreatureLifecycle.forget(
                                bondedPlayer, failedEntity);
                        PlayerRelationshipSettings.forgetContact(
                                bondedPlayer, failedEntity);
                    }
                }
            }
        }
        if (record != null && returnMask) {
            ItemStack returned = repairedMask(record, token);
            player.getInventory().placeItemBackInInventory(returned);
        }
        TrueTransfurCompat.removeOrKeepForm(player);
        player.sendSystemMessage(Component.translatable(
                "message.changed_synergy.revival.failed"));
        ChangedSynergyMod.LOGGER.warn(
                "Could not reconstruct bonded creature for revival token {}{}",
                token,
                provisional == null ? "" : " after spawning provisional entity");
    }

    private static ItemStack repairedMask(CompoundTag record, UUID token) {
        if (record.getBoolean("LatexSample")) {
            CompoundTag root = revivalRoot(token, record.getUUID("Owner"),
                    record.getString("BondName"), record.getString("Form"));
            ItemStack vessel = Syringe.setPureVariant(
                    new ItemStack(ChangedItems.LATEX_SYRINGE.get()),
                    ResourceLocation.parse(record.getString("Form")));
            vessel.getOrCreateTag().put(MASK_ROOT, root);
            return vessel;
        }
        CompoundTag root = revivalRoot(token, record.getUUID("Owner"),
                record.getString("BondName"), record.getString("Form"));
        ItemStack broken = new ItemStack(ChangedSynergyItems.BROKEN_DARK_LATEX_MASK.get());
        broken.getOrCreateTag().put(MASK_ROOT, root);
        return repairMask(broken);
    }

    private static ItemStack brokenMask(
            UUID token, UUID owner, String name, String form) {
        ItemStack stack = new ItemStack(ChangedSynergyItems.BROKEN_DARK_LATEX_MASK.get());
        stack.getOrCreateTag().put(MASK_ROOT, revivalRoot(token, owner, name, form));
        return stack;
    }

    private static ItemStack revivalSample(
            UUID token, UUID owner, String name, String form) {
        ItemStack stack = new ItemStack(ChangedItems.LATEX_BASE.get());
        stack.getOrCreateTag().put(MASK_ROOT, revivalRoot(token, owner, name, form));
        stack.setHoverName(Component.translatable("item.changed_synergy.bonded_latex_sample"));
        return stack;
    }

    private static CompoundTag revivalRoot(UUID token, UUID owner, String name, String form) {
        CompoundTag root = new CompoundTag();
        root.putUUID(TOKEN, token);
        root.putUUID(OWNER, owner);
        root.putString(BOND_NAME, name);
        root.putString(FORM, form);
        return root;
    }

    /** The completed mask is a one-use frame, including copied stacks of its token. */
    private static void consumeTokenMasks(ServerPlayer player, UUID token) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            CompoundTag root = maskData(stack);
            if (root != null
                    && root.hasUUID(TOKEN)
                    && token.equals(root.getUUID(TOKEN))
                    && isRepairedMask(stack)) {
                stack.setCount(0);
            }
        }
        player.inventoryMenu.broadcastChanges();
    }

    @Nullable
    private static CompoundTag maskData(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(MASK_ROOT, Tag.TAG_COMPOUND)
                ? tag.getCompound(MASK_ROOT)
                : null;
    }

    private static Set<UUID> storedBonds(CompoundTag record) {
        Set<UUID> bonds = new LinkedHashSet<>();
        ListTag stored = record.getList("Bonds", Tag.TAG_STRING);
        for (int index = 0; index < stored.size(); index++) {
            try {
                bonds.add(UUID.fromString(stored.getString(index)));
            } catch (IllegalArgumentException ignored) {
                // Ignore a malformed secondary owner and preserve the record.
            }
        }
        return bonds;
    }

    @Nullable
    private static Entity findEntity(ServerPlayer player, UUID uuid) {
        for (ServerLevel level : player.server.getAllLevels()) {
            Entity entity = level.getEntity(uuid);
            if (entity != null) {
                return entity;
            }
        }
        return null;
    }

    /**
     * Death already spawned the dropped Curios and clothing. The revival snapshot was
     * taken before that, so replace those capabilities with whatever is still worn.
     */
    public static void retainUndroppedEquipment(ChangedEntity creature) {
        if (!(creature.level() instanceof ServerLevel level)) return;
        BondedRevivalData data = BondedRevivalData.get(level.getServer());
        CompoundTag record = data.recordForOldEntity(creature.getUUID());
        if (record == null || !record.contains("Snapshot", Tag.TAG_COMPOUND)) return;
        CompoundTag fresh = new CompoundTag();
        creature.saveWithoutId(fresh);
        copyWornEquipment(record.getCompound("Snapshot"), fresh);
        data.setDirty();
    }

    static void copyWornEquipment(CompoundTag snapshot, CompoundTag fresh) {
        CompoundTag freshCaps = fresh.contains("ForgeCaps", Tag.TAG_COMPOUND)
                ? fresh.getCompound("ForgeCaps") : new CompoundTag();
        if (snapshot.contains("ForgeCaps", Tag.TAG_COMPOUND) || !freshCaps.isEmpty()) {
            if (!snapshot.contains("ForgeCaps", Tag.TAG_COMPOUND)) {
                snapshot.put("ForgeCaps", new CompoundTag());
            }
            CompoundTag caps = snapshot.getCompound("ForgeCaps");
            for (String key : new ArrayList<>(caps.getAllKeys())) {
                if (!equipmentCapability(key)) continue;
                if (freshCaps.contains(key, Tag.TAG_COMPOUND)) caps.put(key, freshCaps.getCompound(key).copy());
                else caps.remove(key);
            }
            for (String key : freshCaps.getAllKeys()) {
                if (equipmentCapability(key) && freshCaps.contains(key, Tag.TAG_COMPOUND)) {
                    caps.put(key, freshCaps.getCompound(key).copy());
                }
            }
        }
        if (fresh.contains("ChangedAccessorySlots", Tag.TAG_COMPOUND)) {
            snapshot.put("ChangedAccessorySlots", fresh.getCompound("ChangedAccessorySlots").copy());
        } else {
            snapshot.remove("ChangedAccessorySlots");
        }
    }

    private static boolean equipmentCapability(String key) {
        return key.startsWith("curios:") || key.contains("accessory");
    }

    static void sanitizeSnapshot(CompoundTag snapshot) {
        for (String key : new String[]{
                "UUID", "Pos", "Motion", "Rotation", "Health", "HurtTime",
                "HurtByTimestamp", "DeathTime", "Fire", "Air", "OnGround",
                "FallDistance", "PortalCooldown", "Passengers", "Leash",
                "HandItems", "ArmorItems", "HandDropChances", "ArmorDropChances",
                "ActiveEffects", "Brain"}) {
            snapshot.remove(key);
        }
        // Changed and Changed Addon load other pet settings from the same
        // branch as Inventory. Keep an empty list so that branch still runs.
        for (String key : new String[]{"Inventory", "Items"}) {
            if (snapshot.contains(key, Tag.TAG_LIST)) snapshot.put(key, new ListTag());
            else snapshot.remove(key);
        }
        if (snapshot.contains("ForgeData", Tag.TAG_COMPOUND)) {
            CompoundTag forgeData = snapshot.getCompound("ForgeData");
            forgeData.remove("ChangedSynergyCarriedResource");
            forgeData.remove("ChangedSynergyBondedInventory");
            // A creature that died while friendly-suiting its owner must never respawn
            // with stale FriendlySuit state across any revival path (including offline owners).
            if (forgeData.contains("ChangedSynergySocial", Tag.TAG_COMPOUND)) {
                forgeData.getCompound("ChangedSynergySocial").remove("FriendlySuit");
            }
            // Camp cargo drops at death; reviving the identity must not recreate that inventory or seat.
            for (String key : new String[]{"ChangedSynergyPlayerOutpostCargo", "ChangedSynergyPlayerOutpostWorkBag",
                    "ChangedSynergyPlayerOutpostWorkOutput", "ChangedSynergyPlayerOutpostFarmBatch", "ChangedSynergyPlayerOutpostHaulBatch", "ChangedSynergyPlayerOutpostOwner",
                    "ChangedSynergyPlayerOutpostResting", "ChangedSynergyOutpostMealSeat", "ChangedSynergyOutpostMealPlace",
                    "ChangedSynergyCampMealFood", "ChangedSynergyCampMealOffhand",
                    "ChangedSynergyCampMealUsing", "ChangedSynergyCampMealFinished", "ChangedSynergyCompanionMeal"}) {
                forgeData.remove(key);
            }
        }
    }

    private static void applyMemoryDamage(ChangedEntity revived) {
        CompoundTag root = revived.getPersistentData().getCompound(
                "ChangedSynergyPersonality");
        CompoundTag memories = root.getCompound("PlayerMemories");
        for (String playerId : memories.getAllKeys()) {
            if (!memories.contains(playerId, Tag.TAG_COMPOUND)) {
                continue;
            }
            CompoundTag memory = memories.getCompound(playerId);
            if (memory.contains("Affection", Tag.TAG_INT)) {
                memory.putInt("Affection", memory.getInt("Affection") * 4 / 5);
            }
            for (String key : new String[]{
                    "Encounters", "PatsReceived", "PatsGiven", "GiftFavor",
                    "PlaysTogether", "RescueConcern"}) {
                memory.putInt(key, Math.max(0, memory.getInt(key) * 4 / 5));
            }
            memory.remove("LastPlayed");
            memory.remove("LastCountedEncounter");
            memory.remove("LastInteraction");
            memory.remove("LastRescueConcern");
            memory.remove("RescueConcernUpdated");
        }
    }
}
