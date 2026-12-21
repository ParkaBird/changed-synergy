package net.parkabird.changedsynergy.world.inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.ltxprogrammer.changed.ability.IAbstractChangedEntity;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.Emote;
import net.ltxprogrammer.changed.init.ChangedAbilities;
import net.ltxprogrammer.changed.init.ChangedTags;
import net.ltxprogrammer.changed.process.ProcessEmote;
import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.ltxprogrammer.changed.world.inventory.AbilityRadialMenu;
import net.ltxprogrammer.changed.world.inventory.UpdateableMenu;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.network.NetworkHooks;
import net.parkabird.changedsynergy.ai.BondedOwnerDefenseGoal;
import net.parkabird.changedsynergy.ai.BondReleaseService;
import net.parkabird.changedsynergy.ai.CreaturePersonality;
import net.parkabird.changedsynergy.ai.CreatureRelationshipForgetData;
import net.parkabird.changedsynergy.ai.FactionReputation;
import net.parkabird.changedsynergy.ai.InvoluntaryTransfurNegotiation;
import net.parkabird.changedsynergy.ai.LatexCreatureCombatRules;
import net.parkabird.changedsynergy.ai.LatexSocialMemory;
import net.parkabird.changedsynergy.ai.PlayerRelationshipSettings;
import net.parkabird.changedsynergy.ai.PlayerOutpostData;
import net.parkabird.changedsynergy.command.PlayerOutpostCommand;
import net.minecraft.core.BlockPos;
import net.parkabird.changedsynergy.ai.PlayerRelationshipSettings.Contact;
import net.parkabird.changedsynergy.ai.PlayerRelationshipSettings.Formation;
import net.parkabird.changedsynergy.ai.PlayerRelationshipSettings.DamageFilter;
import net.parkabird.changedsynergy.event.NpcDispositionEvents;
import net.parkabird.changedsynergy.init.ChangedSynergyMenus;

/** Server-authoritative player hub for friendships, bonds and group commands. */
public final class PlayerRelationshipMenu extends AbstractContainerMenu
        implements UpdateableMenu {
    public static final Component TITLE = Component.translatable(
            "container.changed_synergy.relationship_manager");
    private static final String NEXT_ACTIVITY =
            "ChangedSynergyNextRelationshipGroupActivity";
    private static final String NEXT_MEDIATE =
            "ChangedSynergyNextRelationshipMediate";
    private static final String CANCEL_CONFIRMATION =
            "ChangedSynergyRelationshipCancelConfirmation";
    private final Player player;
    private final List<Contact> contacts;
    private Formation formation;
    private DamageFilter damageFilter;
    private final boolean transfurred;
    private final boolean organicStyle;
    private final boolean absorptionNegotiation;
    private final boolean negotiationUsesRelationshipSlot;
    private String outpostAction = "outpost";
    private boolean rallyBoarding;
    @Nullable private BlockPos outpostTarget;
    private long lastCommandTick = Long.MIN_VALUE;
    private long lastHelpTick = Long.MIN_VALUE;
    @Nullable private UUID outpostInvitee;

    public PlayerRelationshipMenu(
            int id,
            Inventory inventory,
            List<Contact> contacts) {
        super(ChangedSynergyMenus.PLAYER_RELATIONSHIPS.get(), id);
        this.player = inventory.player;
        this.contacts = new ArrayList<>(contacts);
        ServerPlayer server = inventory.player instanceof ServerPlayer value
                ? value : null;
        this.formation = server == null
                ? Formation.STANDARD
                : PlayerRelationshipSettings.formation(server);
        this.damageFilter = server == null
                ? DamageFilter.FRIENDS
                : PlayerRelationshipSettings.damageFilter(server);
        var variant = ProcessTransfur.getPlayerTransfurVariant(inventory.player);
        this.transfurred = variant != null && !variant.isTemporaryFromSuit();
        this.organicStyle = transfurred
                && !variant.getParent().getEntityType()
                        .is(ChangedTags.EntityTypes.LATEX);
        this.absorptionNegotiation = server != null
                && InvoluntaryTransfurNegotiation.hasNegotiationWheelEntry(server);
        this.negotiationUsesRelationshipSlot = absorptionNegotiation
                && !hasFreeAbilitySlot(server);
        if (server != null) {
            refreshOutpostAction(server);
            rallyBoarding = net.parkabird.changedsynergy.ai.CompanionSeatingService.rallyAvailable(server);
        }
    }

    public PlayerRelationshipMenu(
            int id,
            Inventory inventory,
            FriendlyByteBuf data) {
        super(ChangedSynergyMenus.PLAYER_RELATIONSHIPS.get(), id);
        this.player = inventory.player;
        this.transfurred = data.readBoolean();
        this.organicStyle = data.readBoolean();
        this.absorptionNegotiation = data.readBoolean();
        this.negotiationUsesRelationshipSlot = data.readBoolean();
        this.formation = enumByOrdinal(
                Formation.values(), data.readVarInt(), Formation.STANDARD);
        this.damageFilter = enumByOrdinal(
                DamageFilter.values(), data.readVarInt(),
                DamageFilter.FRIENDS);
        this.outpostAction = data.readUtf(32);
        this.rallyBoarding = data.readBoolean();
        int count = clampSyncedCount(data.readVarInt());
        this.contacts = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            contacts.add(readContact(data));
        }
    }

    public static void open(ServerPlayer player) {
        List<Contact> contacts = PlayerRelationshipSettings.contacts(player);
        NetworkHooks.openScreen(
                player,
                new SimpleMenuProvider(
                        (id, inventory, viewer) ->
                                new PlayerRelationshipMenu(id, inventory, contacts),
                        TITLE),
                buffer -> writeOpeningData(buffer, player, contacts));
    }

    public List<Contact> getContacts() {
        return List.copyOf(contacts);
    }

    public Formation getFormation() {
        return formation;
    }

    public DamageFilter getDamageFilter() {
        return damageFilter;
    }

    public boolean isTransfurred() {
        return transfurred;
    }

    /** Humans intentionally use the organic frame language with inventory colors. */
    public boolean usesOrganicStyle() {
        return !transfurred || organicStyle;
    }

    public boolean usesAbsorptionNegotiationSlot() {
        return negotiationUsesRelationshipSlot;
    }

    public String outpostAction() { return outpostAction; }
    public boolean canRallyBoarding() { return rallyBoarding; }

    private void refreshOutpostAction(ServerPlayer player) {
        outpostAction = PlayerOutpostCommand.wheelAction(player);
        outpostTarget = PlayerOutpostCommand.lookedAt(player);
        var invitee = outpostAction.equals("invite_outpost") ? PlayerOutpostCommand.wheelInvitee(player) : null;
        outpostInvitee = invitee == null ? null : invitee.getUUID();
    }

    @Override
    public ItemStack quickMoveStack(Player viewer, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player viewer) {
        return net.parkabird.changedsynergy.ai.PlayerControlLocks.canInteract(viewer);
    }

    @Override
    public int getId() {
        return containerId;
    }

    @Override
    public Player getPlayer() {
        return player;
    }

    @Override
    public void update(
            CompoundTag payload,
            LogicalSide receiver,
            @Nullable ServerPlayer origin) {
        String command = payload.getString("command");
        if (receiver == LogicalSide.CLIENT) {
            if ("sync".equals(command)) {
                applyClientSync(payload);
            }
            return;
        }
        if (origin == null || origin != player || !stillValid(origin)) {
            return;
        }
        long now = origin.level().getGameTime();
        if (lastCommandTick != Long.MIN_VALUE && now - lastCommandTick < 3L) {
            return;
        }
        lastCommandTick = now;

        boolean syncHeaderOnly = false;
        boolean skipSync = false;
        switch (command) {
            case "toggle_contact_follow" ->
                    toggleContactFollow(origin, payload);
            case "cancel_relationship" -> cancelRelationship(origin, payload);
            case "withdraw_bond_token" -> {
                if (payload.hasUUID("contact")) net.parkabird.changedsynergy.ai.BondTokenService.withdraw(origin, payload.getUUID("contact"));
                origin.closeContainer();
                skipSync = true;
            }
            case "toggle_group_follow" -> toggleGroupFollow(origin);
            case "cycle_formation" -> {
                formation = PlayerRelationshipSettings.cycleFormation(origin);
                origin.displayClientMessage(Component.translatable(
                        "message.changed_synergy.relationship.formation",
                        Component.translatable(formation.translationKey())), true);
                syncHeaderOnly = true;
            }
            case "shared_activity" -> {
                sharedActivity(origin);
                skipSync = true;
            }
            case "social_signal" -> {
                socialSignal(origin);
                skipSync = true;
            }
            case "request_help" -> {
                requestHelp(origin);
                skipSync = true;
            }
            case "mediate" -> {
                mediate(origin, payload);
                skipSync = true;
            }
            case "cycle_damage_filter" -> {
                damageFilter = PlayerRelationshipSettings.cycleDamageFilter(origin);
                origin.displayClientMessage(Component.translatable(
                        "message.changed_synergy.relationship.damage_filter",
                        Component.translatable(damageFilter.translationKey())), true);
                syncHeaderOnly = true;
            }
            case "open_ability_wheel" -> {
                openAbilityWheel(origin);
                skipSync = true;
            }
            case "open_outpost" -> {
                openOutpost(origin);
                syncHeaderOnly = true;
            }
            case "rally_boarding" -> {
                net.parkabird.changedsynergy.ai.CompanionSeatingService.rally(origin);
                syncHeaderOnly = true;
            }
            default -> {
                return;
            }
        }
        if (!skipSync && origin.containerMenu == this) {
            if (syncHeaderOnly) {
                synchronizeHeader(origin);
            } else {
                synchronize(origin);
            }
        }
    }

    private void openOutpost(ServerPlayer origin) {
        if (outpostAction.equals("invite_outpost")) {
            PlayerOutpostCommand.wheelInvite(origin, outpostInvitee);
            return;
        }
        if (!outpostAction.equals("outpost")) {
            PlayerOutpostCommand.wheelAction(origin, outpostAction, outpostTarget);
            return;
        }
        if (!net.parkabird.changedsynergy.ai.PlayerOutpostService.enabled(origin.level())) {
            origin.displayClientMessage(Component.translatable(
                    "command.changed_synergy.outpost.error.disabled"), true);
        } else if (PlayerOutpostData.get(origin.server).byOwner(origin.getUUID()).isEmpty()) {
            origin.displayClientMessage(Component.translatable(
                    "command.changed_synergy.outpost.error.missing"), true);
        } else {
            PlayerOutpostMenu.open(origin, 0);
        }
    }

    private void cancelRelationship(ServerPlayer origin, CompoundTag payload) {
        if (!payload.hasUUID("contact")) {
            return;
        }
        UUID uuid = payload.getUUID("contact");
        Contact selected = contacts.stream().filter(contact -> contact.uuid().equals(uuid))
                .findFirst().orElse(null);
        if (selected == null) {
            return;
        }
        long now = origin.level().getGameTime();
        CompoundTag pending = origin.getPersistentData().getCompound(CANCEL_CONFIRMATION);
        if (!pending.hasUUID("Target") || !uuid.equals(pending.getUUID("Target"))
                || pending.getLong("Expires") < now) {
            CompoundTag next = new CompoundTag();
            next.putUUID("Target", uuid);
            next.putLong("Expires", now + 200L);
            origin.getPersistentData().put(CANCEL_CONFIRMATION, next);
            origin.displayClientMessage(Component.translatable(
                    selected.bonded() ? "message.changed_synergy.relationship.end_bond_confirm"
                            : "message.changed_synergy.relationship.cancel_confirm", selected.name()), true);
            return;
        }
        origin.getPersistentData().remove(CANCEL_CONFIRMATION);
        if(selected.typeId().equals("minecraft:player")) {
            net.parkabird.changedsynergy.ai.PlayerFriendshipData.get(origin.server).remove(origin.getUUID(),uuid);
            ServerPlayer peer=origin.server.getPlayerList().getPlayer(uuid);
            if(peer!=null&&net.parkabird.changedsynergy.ai.PlayerSocialService.isFollowing(uuid,origin.getUUID()))net.parkabird.changedsynergy.ai.PlayerSocialService.stopFollowing(peer);
            if(net.parkabird.changedsynergy.ai.PlayerSocialService.isFollowing(origin.getUUID(),uuid))net.parkabird.changedsynergy.ai.PlayerSocialService.stopFollowing(origin);
            origin.closeContainer();return;
        }
        if (selected.bonded()) {
            BondReleaseService.release(origin, uuid);
            origin.closeContainer();
            origin.displayClientMessage(Component.translatable("message.changed_synergy.relationship.bond_ended", selected.name()), true);
            return;
        }
        net.parkabird.changedsynergy.ai.BondTokenService.withdraw(origin, uuid);
        ChangedEntity creature = PlayerRelationshipSettings.findLoaded(origin, uuid);
        if (creature != null) {
            CreaturePersonality.forgetRelationship(creature, origin);
        } else {
            CreatureRelationshipForgetData.get(origin.server)
                    .queue(origin.getUUID(), uuid);
        }
        PlayerRelationshipSettings.forgetContact(origin, uuid);
        origin.closeContainer();
        origin.displayClientMessage(Component.translatable(
                "message.changed_synergy.relationship.cancelled", selected.name()), true);
    }

    private void toggleContactFollow(
            ServerPlayer origin,
            CompoundTag payload) {
        if (!payload.hasUUID("contact")) {
            return;
        }
        Contact contact=contacts.stream().filter(value->value.uuid().equals(payload.getUUID("contact"))).findFirst().orElse(null);
        if(contact!=null&&contact.typeId().equals("minecraft:player")) {
            ServerPlayer peer=origin.server.getPlayerList().getPlayer(contact.uuid());
            if(peer!=null&&net.parkabird.changedsynergy.ai.PlayerSocialService.canInteract(origin,peer,net.parkabird.changedsynergy.compat.TrueTransfurCompat.interactionBody(peer)))
                net.parkabird.changedsynergy.ai.PlayerSocialService.requestFollow(origin,peer);
            return;
        }
        ChangedEntity creature = PlayerRelationshipSettings.findLoaded(
                origin, payload.getUUID("contact"));
        if (creature == null) {
            origin.displayClientMessage(Component.translatable(
                    "message.changed_synergy.relationship.contact_unloaded"), true);
            return;
        }
        if (LatexSocialMemory.isPetOwner(creature, origin)
                || LatexSocialMemory.isBonded(creature, origin)) {
            net.parkabird.changedsynergy.ai.CompanionSeatingService.newCommand(creature, origin);
            LatexSocialMemory.setFollowingOwner(
                    creature, !LatexSocialMemory.isFollowingOwner(creature));
            PlayerRelationshipSettings.recallFollowingContact(origin, creature);
            return;
        }
        if (!CreaturePersonality.hasTrustedRelationship(creature, origin)
                || !CreaturePersonality.canFriendFollow(creature, origin)) {
            origin.displayClientMessage(Component.translatable(
                    "message.changed_synergy.relationship.follow_locked"), true);
            return;
        }
        net.parkabird.changedsynergy.ai.CompanionSeatingService.newCommand(creature, origin);
        CreaturePersonality.setSocialFollowing(
                creature,
                origin,
                !CreaturePersonality.isSocialFollowing(creature, origin));
        PlayerRelationshipSettings.recallFollowingContact(origin, creature);
    }

    private void toggleGroupFollow(ServerPlayer origin) {
        List<ChangedEntity> loaded = PlayerRelationshipSettings.loadedRelated(origin);
        boolean shouldFollow = loaded.stream().anyMatch(creature -> {
            if (creature.distanceToSqr(net.parkabird.changedsynergy.compat.TrueTransfurCompat.interactionBody(origin)) <= 16 * 16
                    && net.parkabird.changedsynergy.ai.CompanionSeatingService.canLeaveSeat(creature, origin)) return true;
            if (LatexSocialMemory.isBonded(creature, origin)
                    || LatexSocialMemory.isPetOwner(creature, origin)) {
                return !LatexSocialMemory.isFollowingOwner(creature);
            }
            return CreaturePersonality.canFriendFollow(creature, origin)
                    && !CreaturePersonality.isSocialFollowing(creature, origin);
        });
        int changed = 0;
        for (ChangedEntity creature : loaded) {
            net.parkabird.changedsynergy.ai.CompanionSeatingService.newCommand(creature, origin);
            if (LatexSocialMemory.isBonded(creature, origin)
                    || LatexSocialMemory.isPetOwner(creature, origin)) {
                LatexSocialMemory.setFollowingOwner(creature, shouldFollow);
                changed++;
            } else if (!shouldFollow
                    || CreaturePersonality.canFriendFollow(creature, origin)) {
                CreaturePersonality.setSocialFollowing(
                        creature, origin, shouldFollow);
                changed++;
            }
            if (shouldFollow) PlayerRelationshipSettings.recallFollowingContact(origin, creature);
        }
        origin.displayClientMessage(Component.translatable(
                shouldFollow
                        ? "message.changed_synergy.relationship.group_follow"
                        : "message.changed_synergy.relationship.group_wait",
                changed), true);
    }

    private void sharedActivity(ServerPlayer origin) {
        var body = net.parkabird.changedsynergy.compat.TrueTransfurCompat.interactionBody(origin);
        long now = origin.level().getGameTime();
        long next = origin.getPersistentData().getLong(NEXT_ACTIVITY);
        if (next > now) {
            origin.displayClientMessage(Component.translatable(
                    "message.changed_synergy.relationship.activity_cooldown",
                    Math.max(1L, (next - now + 19L) / 20L)), true);
            return;
        }
        boolean quietRest = origin.isShiftKeyDown();
        Emote emote = quietRest ? Emote.SLEEPY : Emote.CASUAL;
        List<ChangedEntity> nearby = PlayerRelationshipSettings.nearbyRelated(origin, body, 14.0D)
                .stream()
                .filter(creature -> creature.getTarget() == null)
                .filter(creature -> net.parkabird.changedsynergy.ai.SocialAudienceGoal.beginResponse(
                        creature, origin, emote, quietRest ? 100L : 120L, !quietRest))
                .limit(6)
                .toList();
        if (nearby.isEmpty()) {
            origin.displayClientMessage(Component.translatable(
                    "message.changed_synergy.relationship.no_nearby_contacts"), true);
            return;
        }
        ProcessEmote.playerEmote(origin, emote);
        for (ChangedEntity creature : nearby) {
            if (quietRest) {
                creature.heal(2.0F);
            } else {
                CreaturePersonality.adjustFamiliarityFromInteraction(
                        creature, origin, 2);
            }
        }
        if (quietRest) {
            origin.heal(2.0F);
        }
        origin.getPersistentData().putLong(NEXT_ACTIVITY, now + 600L);
        origin.displayClientMessage(Component.translatable(
                quietRest
                        ? "message.changed_synergy.relationship.rest_started"
                        : "message.changed_synergy.relationship.activity_started",
                nearby.size()), true);
    }

    private void socialSignal(ServerPlayer origin) {
        long now = origin.level().getGameTime();
        long next = origin.getPersistentData().getLong("ChangedSynergyNextRelationshipSocialSignal");
        if (now < next) return;
        origin.getPersistentData().putLong("ChangedSynergyNextRelationshipSocialSignal", now + 20L);
        var body = net.parkabird.changedsynergy.compat.TrueTransfurCompat.interactionBody(origin);
        Emote[] signals = {Emote.CASUAL, Emote.HEART, Emote.IDEA, Emote.PAUSE};
        Emote emote = signals[PlayerRelationshipSettings.nextSocialSignal(
                origin, signals.length)];
        ProcessEmote.playerEmote(origin, emote);
        int responses = 0;
        for (ChangedEntity creature : PlayerRelationshipSettings.nearbyRelated(origin, body, 12.0D)) {
            if (creature.hasLineOfSight(body)
                    && net.parkabird.changedsynergy.ai.SocialAudienceGoal.beginResponse(creature, origin,
                            emote == Emote.PAUSE ? Emote.CONFUSED : emote, 60L, false)
                    && ++responses >= 5) break;
        }
    }

    private void requestHelp(ServerPlayer origin) {
        long now = origin.level().getGameTime();
        if (lastHelpTick != Long.MIN_VALUE && now - lastHelpTick < 20L) {
            return;
        }
        lastHelpTick = now;
        LivingEntity threat = origin.getLastHurtByMob();
        if (threat == null
                || !threat.isAlive()
                || origin.tickCount - origin.getLastHurtByMobTimestamp() > 200) {
            threat = origin.level().getEntitiesOfClass(
                            Mob.class,
                            origin.getBoundingBox().inflate(24.0D),
                            mob -> mob.getTarget() == origin
                                    && mob.isAlive()
                                    && (!(mob instanceof ChangedEntity changed)
                                            || NpcDispositionEvents.hasHostileDisposition(
                                                    changed, origin)))
                    .stream()
                    .findFirst()
                    .orElse(null);
        }
        if (threat == null) {
            origin.displayClientMessage(Component.translatable(
                    "message.changed_synergy.relationship.no_threat"), true);
            return;
        }
        int responders = 0;
        for (ChangedEntity creature : PlayerRelationshipSettings.nearbyRelated(origin, origin, 32.0D)) {
            if (creature == threat
                    || !creature.canAttack(threat)
                    || threat instanceof ChangedEntity other
                            && (LatexCreatureCombatRules.areCompatriots(creature, other)
                                    || CreaturePersonality.hasTrustedRelationship(other, origin)
                                    || LatexSocialMemory.isOwnedOrBonded(other, origin))) {
                continue;
            }
            boolean bonded = LatexSocialMemory.isOwnedOrBonded(creature, origin);
            if (bonded) {
                if (!BondedOwnerDefenseGoal.allowsConfiguredDefense(
                        creature, origin, threat)) {
                    continue;
                }
            } else if (!net.parkabird.changedsynergy.ai.PlayerOutpostService.mayAttackTarget(creature, threat)
                    || LatexSocialMemory.rejectsFollowingCombatTarget(creature, threat)
                    || (threat instanceof ChangedEntity otherThreat
                            && LatexCreatureCombatRules.sharePlayerAlliance(creature, otherThreat))) {
                continue;
            }
            LatexSocialMemory.authorizePetDefense(creature, threat, 240L);
            creature.setTarget(threat);
            creature.setAggressive(true);
            responders++;
        }
        origin.displayClientMessage(Component.translatable(
                responders > 0
                        ? "message.changed_synergy.relationship.help_answered"
                        : "message.changed_synergy.relationship.help_unanswered",
                responders), true);
    }

    private void mediate(ServerPlayer origin, CompoundTag payload) {
        if (!net.parkabird.changedsynergy.ai.PlayerControlLocks.canInteract(origin)
                || net.ltxprogrammer.changed.process.ProcessTransfur.isPlayerTransfurred(origin)) return;
        long now = origin.level().getGameTime();
        long next = origin.getPersistentData().getLong(NEXT_MEDIATE);
        if (next > now) {
            origin.displayClientMessage(Component.translatable(
                    "message.changed_synergy.relationship.activity_cooldown",
                    Math.max(1L, (next - now + 19L) / 20L)), true);
            return;
        }
        var body = net.parkabird.changedsynergy.compat.TrueTransfurCompat.interactionBody(origin);
        if (!payload.hasUUID("contact")) {
            return;
        }
        ChangedEntity mediator = PlayerRelationshipSettings.findLoaded(
                origin, payload.getUUID("contact"));
        if (mediator == null || mediator.level() != origin.level()
                || mediator.distanceToSqr(body) > 24.0D * 24.0D
                || !CreaturePersonality.hasTrustedRelationship(mediator, origin)) {
            origin.displayClientMessage(Component.translatable(
                    "message.changed_synergy.relationship.mediator_unavailable"), true);
            return;
        }
        String group = FactionReputation.groupId(mediator);
        int calmed = 0;
        for (ChangedEntity candidate : origin.level().getEntitiesOfClass(
                ChangedEntity.class,
                  body.getBoundingBox().inflate(16.0D),
                creature -> creature != mediator && creature.isAlive())) {
            if (!group.equals(FactionReputation.groupId(candidate))
                    || !net.parkabird.changedsynergy.ai.RelationshipFavorService.canMakePeace(candidate, origin)
                    || (LatexSocialMemory.isProvoked(candidate, origin) || FactionReputation.isHostile(candidate, origin))
                        && !CreaturePersonality.hasEstablishedRelationship(candidate, origin)) {
                continue;
            }
            LatexSocialMemory.reconcileRelationship(candidate, origin);
            net.parkabird.changedsynergy.event.LatexSocialEvents.clearPendingCombatReactions(candidate, origin);
            net.parkabird.changedsynergy.ai.TakeoverConflictMemory.clear(candidate, origin);
            LatexSocialMemory.beginTruce(candidate, origin, 600L);
            LatexSocialMemory.clearHostilityToward(candidate, origin);
            candidate.setTarget(null);
            CreaturePersonality.adjustFamiliarityFromInteraction(
                    candidate, origin, 1);
            calmed++;
        }
        if (calmed > 0) {
            origin.getPersistentData().putLong(NEXT_MEDIATE, now + 200L);
        }
        origin.displayClientMessage(Component.translatable(
                calmed > 0
                        ? "message.changed_synergy.relationship.mediation_success"
                        : "message.changed_synergy.relationship.mediation_none",
                mediator.getDisplayName(), calmed), true);
    }

    private void openAbilityWheel(ServerPlayer origin) {
        var variant = ProcessTransfur.getPlayerTransfurVariant(origin);
        if (variant == null || variant.isTemporaryFromSuit()) {
            return;
        }
        origin.openMenu(new SimpleMenuProvider(
                (id, inventory, viewer) -> new AbilityRadialMenu(id, inventory),
                AbilityRadialMenu.CONTAINER_TITLE));
    }

    private void synchronizeHeader(ServerPlayer origin) {
        CompoundTag payload = new CompoundTag();
        payload.putString("command", "sync");
        payload.putInt("formation", formation.ordinal());
        payload.putInt("damage_filter", damageFilter.ordinal());
        refreshOutpostAction(origin);
        payload.putString("outpost_action", outpostAction);
        rallyBoarding = net.parkabird.changedsynergy.ai.CompanionSeatingService.rallyAvailable(origin);
        payload.putBoolean("rally_boarding", rallyBoarding);
        setDirty(payload);
    }

    private void synchronize(ServerPlayer origin) {
        contacts.clear();
        contacts.addAll(PlayerRelationshipSettings.contacts(origin));
        CompoundTag payload = new CompoundTag();
        payload.putString("command", "sync");
        payload.putInt("formation", formation.ordinal());
        payload.putInt("damage_filter", damageFilter.ordinal());
        refreshOutpostAction(origin);
        payload.putString("outpost_action", outpostAction);
        rallyBoarding = net.parkabird.changedsynergy.ai.CompanionSeatingService.rallyAvailable(origin);
        payload.putBoolean("rally_boarding", rallyBoarding);
        ListTag list = new ListTag();
        for (Contact contact : contacts) {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("uuid", contact.uuid());
            tag.putBoolean("following", contact.following());
            tag.putBoolean("loaded", contact.loaded());
            tag.putBoolean("sameDimension", contact.sameDimension());
            tag.putString("dimension", contact.dimension());
            tag.putBoolean("hasLastLocation", contact.hasLastLocation());
            tag.putInt("lastX", contact.lastX());
            tag.putInt("lastY", contact.lastY());
            tag.putInt("lastZ", contact.lastZ());
            tag.putFloat("health", contact.health());
            tag.putFloat("maxHealth", contact.maxHealth());
            tag.putInt("familiarity", contact.familiarity());
            tag.putBoolean("pureWhiteAdapted", contact.pureWhiteAdapted());
            tag.putString("holderName", contact.holderName());
            tag.putBoolean("holderControls", contact.holderControls());
            list.add(tag);
        }
        payload.put("contacts", list);
        setDirty(payload);
    }

    private void applyClientSync(CompoundTag payload) {
        outpostAction = payload.getString("outpost_action");
        rallyBoarding = payload.getBoolean("rally_boarding");
        formation = enumByOrdinal(
                Formation.values(), payload.getInt("formation"), Formation.STANDARD);
        damageFilter = enumByOrdinal(
                DamageFilter.values(), payload.getInt("damage_filter"),
                DamageFilter.FRIENDS);
        ListTag list = payload.getList("contacts", Tag.TAG_COMPOUND);
        for (int index = 0; index < list.size(); index++) {
            CompoundTag update = list.getCompound(index);
            if (!update.hasUUID("uuid")) {
                continue;
            }
            UUID uuid = update.getUUID("uuid");
            for (int contactIndex = 0; contactIndex < contacts.size(); contactIndex++) {
                Contact old = contacts.get(contactIndex);
                if (!old.uuid().equals(uuid)) {
                    continue;
                }
                contacts.set(contactIndex, new Contact(
                        old.uuid(), old.entityId(), old.name(), old.typeId(),
                        update.getString("dimension"),
                        update.getBoolean("hasLastLocation"),
                        update.getInt("lastX"), update.getInt("lastY"),
                        update.getInt("lastZ"), old.bonded(), update.getBoolean("loaded"),
                        update.getBoolean("sameDimension"),
                        update.getBoolean("following"),
                        update.getBoolean("pureWhiteAdapted"),
                        update.getInt("familiarity"),
                        update.getFloat("health"),
                        update.getFloat("maxHealth"), old.tokenReserved(), old.campmate(),
                        update.getString("holderName"), update.getBoolean("holderControls")));
                break;
            }
        }
    }

    private static void writeOpeningData(
            FriendlyByteBuf buffer,
            ServerPlayer player,
            List<Contact> contacts) {
        var variant = ProcessTransfur.getPlayerTransfurVariant(player);
        boolean transfurred = variant != null && !variant.isTemporaryFromSuit();
        boolean organic = transfurred
                && !variant.getParent().getEntityType()
                        .is(ChangedTags.EntityTypes.LATEX);
        buffer.writeBoolean(transfurred);
        buffer.writeBoolean(organic);
        boolean absorption = InvoluntaryTransfurNegotiation
                .hasNegotiationWheelEntry(player);
        buffer.writeBoolean(absorption);
        buffer.writeBoolean(absorption && !hasFreeAbilitySlot(player));
        buffer.writeVarInt(PlayerRelationshipSettings.formation(player).ordinal());
        buffer.writeVarInt(PlayerRelationshipSettings.damageFilter(player).ordinal());
        buffer.writeUtf(PlayerOutpostCommand.wheelAction(player), 32);
        buffer.writeBoolean(net.parkabird.changedsynergy.ai.CompanionSeatingService.rallyAvailable(player));
        int contactCount = Math.min(64, contacts.size());
        buffer.writeVarInt(contactCount);
        for (int index = 0; index < contactCount; index++) {
            writeContact(buffer, contacts.get(index));
        }
    }

    public static int clampSyncedCount(int count) {
        return Math.max(0, Math.min(64, count));
    }

    public static boolean hasFreeAbilitySlot(@Nullable ServerPlayer player) {
        if (player == null) {
            return false;
        }
        var variant = ProcessTransfur.getPlayerTransfurVariant(player);
        if (variant == null || variant.isTemporaryFromSuit()) {
            return false;
        }
        long visibleAbilities = variant.abilityInstances.keySet().stream()
                .filter(ability -> ability != ChangedAbilities.SELECT_HAIRSTYLE.get()
                        || ability.canUse(IAbstractChangedEntity.forPlayer(player)))
                .count();
        return visibleAbilities < 8L;
    }

    static void writeContact(FriendlyByteBuf buffer, Contact contact) {
        buffer.writeUUID(contact.uuid());
        buffer.writeVarInt(contact.entityId() + 1);
        buffer.writeUtf(contact.name(), 96);
        buffer.writeUtf(contact.typeId(), 128);
        buffer.writeUtf(contact.dimension(), 128);
        buffer.writeBoolean(contact.hasLastLocation());
        buffer.writeInt(contact.lastX());
        buffer.writeInt(contact.lastY());
        buffer.writeInt(contact.lastZ());
        buffer.writeBoolean(contact.bonded());
        buffer.writeBoolean(contact.loaded());
        buffer.writeBoolean(contact.sameDimension());
        buffer.writeBoolean(contact.following());
        buffer.writeBoolean(contact.pureWhiteAdapted());
        buffer.writeInt(contact.familiarity());
        buffer.writeFloat(contact.health());
        buffer.writeFloat(contact.maxHealth());
        buffer.writeBoolean(contact.tokenReserved());
        buffer.writeBoolean(contact.campmate());
        buffer.writeUtf(contact.holderName(), 64);
        buffer.writeBoolean(contact.holderControls());
    }

    static Contact readContact(FriendlyByteBuf buffer) {
        return new Contact(
                buffer.readUUID(),
                buffer.readVarInt() - 1,
                buffer.readUtf(96),
                buffer.readUtf(128),
                buffer.readUtf(128),
                buffer.readBoolean(),
                buffer.readInt(),
                buffer.readInt(),
                buffer.readInt(),
                buffer.readBoolean(),
                buffer.readBoolean(),
                buffer.readBoolean(),
                buffer.readBoolean(),
                buffer.readBoolean(),
                buffer.readInt(),
                buffer.readFloat(),
                buffer.readFloat(), buffer.readBoolean(), buffer.readBoolean(),
                buffer.readUtf(64), buffer.readBoolean());
    }

    private static <T> T enumByOrdinal(T[] values, int ordinal, T fallback) {
        return ordinal >= 0 && ordinal < values.length
                ? values[ordinal] : fallback;
    }
}
