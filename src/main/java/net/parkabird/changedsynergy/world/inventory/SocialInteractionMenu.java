package net.parkabird.changedsynergy.world.inventory;

import net.parkabird.changedsynergy.ai.CreatureGrabService;

import javax.annotation.Nullable;
import java.util.UUID;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.world.inventory.UpdateableMenu;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.LogicalSide;
import net.parkabird.changedsynergy.ai.CreaturePersonality;
import net.parkabird.changedsynergy.ai.CreaturePersonality.RelationshipTier;
import net.parkabird.changedsynergy.ai.CreaturePersonality.MemorySummary;
import net.parkabird.changedsynergy.ai.CreaturePersonality.Trait;
import net.parkabird.changedsynergy.ai.CreatureLifeMemory;
import net.parkabird.changedsynergy.ai.CreatureLifeMemory.GroupRole;
import net.parkabird.changedsynergy.ai.CreatureLifeMemory.RoutineState;
import net.parkabird.changedsynergy.ai.CreatureCommunityData;
import net.parkabird.changedsynergy.ai.CreatureSettlementService;
import net.parkabird.changedsynergy.ai.FactionReputation;
import net.parkabird.changedsynergy.ai.FactionReputation.Standing;
import net.parkabird.changedsynergy.ai.HunterFaction;
import net.parkabird.changedsynergy.ai.CreatureSocialProfile;
import net.parkabird.changedsynergy.ai.HumanIntent;
import net.parkabird.changedsynergy.ai.HypnosisProfile;
import net.parkabird.changedsynergy.ai.HypnosisQteService;
import net.parkabird.changedsynergy.ai.InvoluntaryTransfurNegotiation;
import net.parkabird.changedsynergy.ai.InvoluntaryTransfurNegotiation.Approach;
import net.parkabird.changedsynergy.ai.InvoluntaryTransfurNegotiation.Mode;
import net.parkabird.changedsynergy.ai.InvoluntaryTransfurNegotiation.Reason;
import net.parkabird.changedsynergy.ai.InvoluntaryTransfurNegotiation.View;
import net.parkabird.changedsynergy.ai.LatexSocialMemory;
import net.parkabird.changedsynergy.ai.SynergyPatService;
import net.parkabird.changedsynergy.ai.RelationshipFavorService;
import net.parkabird.changedsynergy.ai.RelationshipFavorService.Result;
import net.parkabird.changedsynergy.ai.ProvisionerTradeService;
import net.parkabird.changedsynergy.ai.SocialAudienceGoal;
import net.parkabird.changedsynergy.ai.SharedRestGoal;
import net.parkabird.changedsynergy.ai.VoluntaryBondTransfurService;
import net.parkabird.changedsynergy.ai.NativeBondInvitationService;
import net.parkabird.changedsynergy.ai.BondTokenService;
import net.parkabird.changedsynergy.ChangedSynergyConfig;
import net.parkabird.changedsynergy.advancement.SynergyAdvancements;
import net.parkabird.changedsynergy.dialogue.NpcDialogue;
import net.parkabird.changedsynergy.dialogue.NpcDialogue.Cue;
import net.parkabird.changedsynergy.event.LatexSocialEvents;
import net.parkabird.changedsynergy.init.ChangedSynergyMenus;
import net.parkabird.changedsynergy.init.ChangedSynergyGameRules;

/** Changed-style radial menu for an established non-bonded relationship. */
public final class SocialInteractionMenu extends AbstractContainerMenu
        implements UpdateableMenu {
    private static final String NEXT_SHARED_REST = "ChangedSynergyNextSharedRest";
    private final Player player;
    @Nullable
    private final ChangedEntity creature;
    private boolean following;
    private final int familiarity;
    private final RelationshipTier tier;
    private final Trait dominantTrait;
    private final HumanIntent humanIntent;
    private final boolean organic;
    private final boolean bonded;
    private final boolean negotiation;
    private final boolean virtualAbsorptionNegotiation;
    private final boolean negotiationAvailable;
    private final boolean trustedRelationship;
    private final boolean voluntaryBondAvailable;
    private final boolean nativeBondAvailable;
    private final boolean foodBribeAvailable;
    private final boolean felineFoodBribe;
    private final boolean provisionerTradeAvailable;
    @Nullable
    private View negotiationView;
    private final PanelData panelData;
    private final Component negotiationSpeakerName;
    private final CompoundTag negotiationAppearance;
    private boolean audienceReleased;
    @Nullable private UUID socialPlayerId;
    @Nullable private LivingEntity socialPlayerBody;
    private Component socialPlayerName = Component.empty();
    private String socialPlayerAccount = "";
    private boolean instinctPlayer;
    private CompoundTag progression = new CompoundTag();
    private long openedAt;

    public SocialInteractionMenu(int id, Inventory inventory, ServerPlayer recipient, LivingEntity body) {
        this(id, inventory, false);
        this.socialPlayerId = recipient.getUUID();
        this.socialPlayerBody = body;
        this.socialPlayerName = recipient.getDisplayName();
        this.socialPlayerAccount = recipient.getGameProfile().getName();
        this.instinctPlayer = body instanceof ChangedEntity
                && net.parkabird.changedsynergy.compat.TrueTransfurCompat.isInstinctBody((ChangedEntity)body);
        this.following = net.parkabird.changedsynergy.ai.PlayerSocialService.isFollowing(recipient.getUUID(), player.getUUID());
        this.progression = playerProgression((ServerPlayer)inventory.player,recipient);
    }

    public boolean isPlayerMode() { return socialPlayerId != null; }
    private static CompoundTag playerProgression(ServerPlayer viewer,ServerPlayer recipient) {
        CompoundTag state=new CompoundTag();state.putBoolean("PlayerEligible",net.parkabird.changedsynergy.ai.PlayerFriendshipData.eligible(viewer,recipient));
        state.putBoolean("PlayerFriends",net.parkabird.changedsynergy.ai.PlayerFriendshipData.friends(viewer,recipient));
        var pair=net.parkabird.changedsynergy.ai.PlayerFriendshipData.get(viewer.server).find(viewer.getUUID(),recipient.getUUID());
        state.putInt("PlayerFamiliarity",pair==null?0:pair.familiarity);return state;
    }
    @Nullable public LivingEntity getSocialPlayerBody() { return socialPlayerBody; }
    public Component getSocialPlayerName() { return socialPlayerName; }
    public String getSocialPlayerAccount() { return socialPlayerAccount; }
    public boolean isInstinctPlayer() { return instinctPlayer; }

    public SocialInteractionMenu(
            int id,
            Inventory inventory,
            ChangedEntity creature) {
        this(id, inventory, creature, false, false);
    }

    public SocialInteractionMenu(
            int id,
            Inventory inventory,
            ChangedEntity creature,
            boolean bonded) {
        this(id, inventory, creature, bonded, false);
    }

    public SocialInteractionMenu(
            int id,
            Inventory inventory,
            ChangedEntity creature,
            boolean bonded,
            boolean negotiation) {
        super(ChangedSynergyMenus.SOCIAL_INTERACTION.get(), id);
        this.player = inventory.player;
        this.creature = creature;
        if (inventory.player instanceof ServerPlayer server) this.progression = progression(creature, server);
        ServerPlayer serverPlayer = inventory.player instanceof ServerPlayer server
                ? server : null;
        this.following = serverPlayer != null
                && (bonded
                        ? LatexSocialMemory.isFollowingOwner(creature)
                        : CreaturePersonality.isSocialFollowing(
                                creature, serverPlayer));
        this.familiarity = serverPlayer == null
                ? 0 : CreaturePersonality.familiarity(creature, serverPlayer);
        this.tier = serverPlayer == null
                ? RelationshipTier.STRANGER
                : CreaturePersonality.relationshipTier(creature, serverPlayer);
        this.dominantTrait = CreaturePersonality.dominantTrait(creature);
        this.humanIntent = HumanIntent.of(creature);
        this.organic = LatexSocialMemory.isOrganic(creature);
        this.bonded = bonded;
        this.negotiation = negotiation;
        this.virtualAbsorptionNegotiation = false;
        this.negotiationView = serverPlayer != null && negotiation
                ? InvoluntaryTransfurNegotiation.view(serverPlayer).orElse(null)
                : null;
        this.negotiationAvailable = serverPlayer != null
                && !negotiation
                && InvoluntaryTransfurNegotiation.canNegotiate(
                        serverPlayer, creature);
        this.trustedRelationship = serverPlayer != null
                && CreaturePersonality.hasTrustedRelationship(
                        creature, serverPlayer);
        this.voluntaryBondAvailable = serverPlayer != null
                && !bonded
                && !negotiation
                && VoluntaryBondTransfurService.canOffer(
                        creature, serverPlayer);
        this.nativeBondAvailable = serverPlayer != null && !bonded && !negotiation
                && NativeBondInvitationService.canOffer(creature, serverPlayer);
        this.foodBribeAvailable = serverPlayer != null
                && negotiation
                && InvoluntaryTransfurNegotiation.canOfferFoodBribe(
                        serverPlayer, creature);
        this.felineFoodBribe = serverPlayer != null
                && negotiation
                && InvoluntaryTransfurNegotiation.usesFelineFoodBribe(
                        serverPlayer, creature);
        this.provisionerTradeAvailable = serverPlayer != null
                && !negotiation
                && ProvisionerTradeService.canOpen(creature, serverPlayer);
        this.panelData = PanelData.of(creature, serverPlayer);
        this.negotiationSpeakerName = creature.getDisplayName();
        this.negotiationAppearance = new CompoundTag();
    }

    /** Server-side menu for the voice/body currently surrounding the player. */
    public SocialInteractionMenu(
            int id,
            Inventory inventory,
            boolean virtualAbsorptionNegotiation) {
        super(ChangedSynergyMenus.SOCIAL_INTERACTION.get(), id);
        this.player = inventory.player;
        this.creature = null;
        ServerPlayer serverPlayer = inventory.player instanceof ServerPlayer server
                ? server : null;
        this.following = false;
        this.familiarity = 0;
        this.tier = RelationshipTier.STRANGER;
        this.dominantTrait = serverPlayer == null
                ? Trait.CURIOUS
                : InvoluntaryTransfurNegotiation
                        .absorptionSourceTrait(serverPlayer);
        this.humanIntent = HumanIntent.GREET;
        this.organic = false;
        this.bonded = false;
        this.negotiation = virtualAbsorptionNegotiation;
        this.virtualAbsorptionNegotiation = virtualAbsorptionNegotiation;
        this.negotiationView = serverPlayer == null
                ? null
                : InvoluntaryTransfurNegotiation.view(serverPlayer)
                        .orElse(null);
        this.negotiationAvailable = false;
        this.trustedRelationship = false;
        this.voluntaryBondAvailable = false;
        this.nativeBondAvailable = false;
        this.foodBribeAvailable = serverPlayer != null
                && InvoluntaryTransfurNegotiation.canOfferFoodBribe(
                        serverPlayer, null);
        this.felineFoodBribe = serverPlayer != null
                && InvoluntaryTransfurNegotiation.usesFelineFoodBribe(
                        serverPlayer, null);
        this.provisionerTradeAvailable = false;
        this.panelData = PanelData.empty();
        this.negotiationSpeakerName = serverPlayer == null
                ? Component.translatable(
                        "menu.changed_synergy.negotiation.surrounding_creature")
                : InvoluntaryTransfurNegotiation
                        .absorptionSourceName(serverPlayer);
        this.negotiationAppearance = serverPlayer == null
                ? new CompoundTag()
                : InvoluntaryTransfurNegotiation
                        .absorptionSourceAppearance(serverPlayer);
    }

    public SocialInteractionMenu(
            int id,
            Inventory inventory,
            FriendlyByteBuf extraData) {
        super(ChangedSynergyMenus.SOCIAL_INTERACTION.get(), id);
        this.player = inventory.player;
        Entity entity = inventory.player.level().getEntity(extraData.readVarInt());
        this.creature = entity instanceof ChangedEntity changed ? changed : null;
        this.following = extraData.readBoolean();
        this.familiarity = extraData.readVarInt();
        this.tier = enumByOrdinal(
                RelationshipTier.values(), extraData.readVarInt(), RelationshipTier.STRANGER);
        this.dominantTrait = enumByOrdinal(
                Trait.values(), extraData.readVarInt(), Trait.CURIOUS);
        this.humanIntent = enumByOrdinal(
                HumanIntent.values(), extraData.readVarInt(), HumanIntent.GREET);
        this.organic = extraData.readBoolean();
        this.bonded = extraData.readBoolean();
        this.negotiation = extraData.readBoolean();
        this.virtualAbsorptionNegotiation = extraData.readBoolean();
        this.negotiationView = negotiation
                ? readNegotiationView(extraData) : null;
        this.negotiationAvailable = extraData.readBoolean();
        this.trustedRelationship = extraData.readBoolean();
        this.voluntaryBondAvailable = extraData.readBoolean();
        this.nativeBondAvailable = extraData.readBoolean();
        this.foodBribeAvailable = extraData.readBoolean();
        this.felineFoodBribe = extraData.readBoolean();
        this.provisionerTradeAvailable = extraData.readBoolean();
        this.panelData = PanelData.read(extraData);
        if (virtualAbsorptionNegotiation) {
            this.negotiationSpeakerName = extraData.readComponent();
            CompoundTag appearance = extraData.readNbt();
            this.negotiationAppearance = appearance == null
                    ? new CompoundTag() : appearance;
        } else {
            this.negotiationSpeakerName = creature == null
                    ? Component.translatable(
                            "menu.changed_synergy.negotiation.surrounding_creature")
                    : creature.getDisplayName();
            this.negotiationAppearance = new CompoundTag();
        }
        if (extraData.readBoolean()) {
            this.socialPlayerId = extraData.readUUID();
            this.socialPlayerName = extraData.readComponent();
            this.socialPlayerAccount = extraData.readUtf(16);
            Entity body = inventory.player.level().getEntity(extraData.readVarInt());
            UUID bodyId = extraData.readUUID();
            this.socialPlayerBody = body instanceof LivingEntity living && body.getUUID().equals(bodyId) ? living : null;
            this.instinctPlayer = extraData.readBoolean();
        }
        CompoundTag growth = extraData.readNbt();
        this.progression = growth == null ? new CompoundTag() : growth;
        this.openedAt = inventory.player.level().getGameTime();
    }

    public CompoundTag getProgression() { return progression; }

    public long giftWaitSeconds() {
        return Math.max(0, progression.getLong("GiftWait") - (player.level().getGameTime() - openedAt) + 19) / 20;
    }

    private static CompoundTag progression(ChangedEntity creature, ServerPlayer player) {
        CompoundTag data = new CompoundTag();
        data.putBoolean("StoryNpc",net.parkabird.changedsynergy.npc.StoryNpcService.isNpc(creature));
        data.putBoolean("StandaloneNpc",net.parkabird.changedsynergy.ai.NaturalCampService.isStandaloneStoryNpc(creature));
        data.putBoolean("NoNpcDialogue",net.parkabird.changedsynergy.npc.StoryNpcService.isNpc(creature)&&!net.parkabird.changedsynergy.npc.NpcConversations.canOpen(creature));
        data.putBoolean("CampDialogue",net.parkabird.changedsynergy.npc.CampLifeService.mainCamp(creature));
        data.putBoolean("LocalCamp",net.parkabird.changedsynergy.ai.NaturalCampService.member(creature));
        data.putInt("BehaviorTrait", CreaturePersonality.has(creature, Trait.PLAYFUL) ? Trait.PLAYFUL.ordinal()
                : CreaturePersonality.has(creature, Trait.POLITE) ? Trait.POLITE.ordinal() : -1);
        data.putBoolean("Balanced", CreaturePersonality.balanced());
        data.putBoolean("BasicWheel", data.getBoolean("StoryNpc") || data.getBoolean("CampDialogue") || RelationshipFavorService.canOpenBasicWheel(creature, player));
        data.putInt("StrangerLimit", ChangedSynergyConfig.COMMON.strangerAffectionLimit.get());
        data.putInt("Allowance", CreaturePersonality.careAllowance(creature, player));
        data.putLong("GiftWait", CreaturePersonality.giftCooldownRemaining(creature, player));
        data.putBoolean("TokenRequired", ChangedSynergyConfig.COMMON.bondTokensRequired.get());
        data.put("Token", BondTokenService.required(creature).save(new CompoundTag()));
        data.putBoolean("TokenReserved", BondTokenService.reservedFor(creature, player));
        data.putBoolean("ReservedElsewhere", BondTokenService.reservedElsewhere(creature, player));
        data.putBoolean("Recognized", CreaturePersonality.recognizesBond(creature, player));
        data.putBoolean("CanFriendlyTransfur", VoluntaryBondTransfurService.canOfferFriendly(creature, player));
        data.putBoolean("CanReverseTransfur", InvoluntaryTransfurNegotiation.canBondedReversal(creature, player));
        data.putBoolean("CanPermanentTransfur", VoluntaryBondTransfurService.canOfferPermanent(creature, player));
        data.putString("SeatAction", net.parkabird.changedsynergy.ai.CompanionSeatingService.action(creature, player));
        return data;
    }

    @Nullable
    public ChangedEntity getCreature() {
        return creature;
    }

    public boolean isFollowing() {
        return following;
    }

    public int getFamiliarity() {
        return familiarity;
    }

    public RelationshipTier getTier() {
        return tier;
    }

    public Trait getDominantTrait() {
        return dominantTrait;
    }

    @Nullable public Trait getBehaviorTrait() {
        Trait trait = enumByOrdinal(Trait.values(), progression.getInt("BehaviorTrait"), null);
        return trait != null && trait.behaviorOnly() ? trait : null;
    }

    public HumanIntent getHumanIntent() {
        return humanIntent;
    }

    public boolean isOrganic() {
        return organic;
    }

    public boolean isBondedMode() {
        return bonded;
    }

    public boolean isNegotiationMode() {
        return negotiation;
    }

    public boolean isVirtualAbsorptionNegotiation() {
        return virtualAbsorptionNegotiation;
    }

    public Component getNegotiationSpeakerName() {
        return negotiationSpeakerName;
    }

    public CompoundTag getNegotiationAppearance() {
        return negotiationAppearance;
    }

    public boolean isVoluntaryBondAvailable() {
        return voluntaryBondAvailable;
    }

    public boolean isNativeBondAvailable() {
        return nativeBondAvailable;
    }

    public boolean isFoodBribeAvailable() {
        return foodBribeAvailable;
    }

    public boolean isFelineFoodBribe() {
        return felineFoodBribe;
    }

    public boolean isProvisionerTradeAvailable() {
        return provisionerTradeAvailable;
    }

    public boolean isNegotiationAvailable() {
        return negotiationAvailable;
    }

    public boolean hasTrustedRelationship() {
        return trustedRelationship;
    }

    public Mode getNegotiationMode() {
        return negotiationView != null
                ? negotiationView.mode() : Mode.ASSIMILATION;
    }

    public Reason getNegotiationReason() {
        return negotiationView != null
                ? negotiationView.reason() : Reason.COMPANION_SEEKING;
    }

    public int getNegotiationProgress() {
        return negotiationView != null ? negotiationView.progress() : 0;
    }

    public int getNegotiationRequired() {
        return negotiationView != null ? negotiationView.required() : 1;
    }

    public int getNegotiationPercent() {
        return negotiationView != null ? negotiationView.percent() : 0;
    }

    public int getNegotiationAttempts() {
        return negotiationView != null ? negotiationView.attempts() : 0;
    }

    public int getNegotiationRemainingApproaches() {
        return negotiationView != null
                ? negotiationView.remainingApproaches() : 0;
    }

    public boolean isNegotiationApproachUsed(Approach approach) {
        return negotiationView != null && negotiationView.used(approach);
    }

    public Approach getSuggestedNegotiationApproach() {
        return negotiationView == null
                ? Approach.REASON
                : negotiationView.suggestedApproach()
                        .orElse(Approach.REASON);
    }

    public String getNegotiationDifficultyKey() {
        return negotiationView != null
                ? negotiationView.difficultyKey()
                : "menu.changed_synergy.negotiation.difficulty.normal";
    }

    public boolean isSpecialCompletionNegotiation() {
        return negotiationView != null && negotiationView.specialCompletion();
    }

    public boolean isWhiteKnightSplitNegotiation() {
        return negotiationView != null && negotiationView.whiteKnightSplit();
    }

    public HunterFaction getFaction() {
        return panelData.faction();
    }

    public String getReputationGroupTranslationKey() {
        return panelData.reputationGroupTranslationKey();
    }

    public Standing getFactionStanding() {
        return panelData.standing();
    }

    public int getReputation() {
        return panelData.reputation();
    }

    public GroupRole getRole() {
        return panelData.role();
    }

    public RoutineState getRoutine() {
        return panelData.routine();
    }

    public boolean isLifeEnabled() {
        return panelData.lifeEnabled();
    }

    public int getEncounters() {
        return panelData.encounters();
    }

    public int getPats() {
        return panelData.pats();
    }

    public int getPlays() {
        return panelData.plays();
    }

    public boolean hasCommunity() {
        return panelData.communityStorage() != CommunityStorage.NONE;
    }

    public int getStoredItems() {
        return panelData.storedItems();
    }

    public int getFoodDelivered() {
        return panelData.foodDelivered();
    }

    public int getMaterialsDelivered() {
        return panelData.materialsDelivered();
    }

    public int getRoleStat(int index) {
        return switch (index) {
            case 0 -> panelData.roleStat0();
            case 1 -> panelData.roleStat1();
            case 2 -> panelData.roleStat2();
            default -> 0;
        };
    }

    public CommunityStorage getCommunityStorage() {
        return panelData.communityStorage();
    }

    public boolean canFriendFollow() {
        return isPlayerMode() || bonded || tier == RelationshipTier.FAMILIAR
                || tier == RelationshipTier.CLOSE;
    }

    public boolean canFriendInventory() {
        return !progression.getBoolean("StoryNpc") && !negotiation && trustedRelationship && tier == RelationshipTier.CLOSE;
    }

    public void toggleLocalFollowing() {
        following = !following;
    }

    @Override
    public ItemStack quickMoveStack(Player viewer, int slotIndex) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player viewer) {
        if (!net.parkabird.changedsynergy.ai.PlayerControlLocks.canInteract(viewer)) {
            return false;
        }
        if (viewer instanceof ServerPlayer server && net.parkabird.changedsynergy.compat.TrueTransfurCompat.isNonInteractive(server)) return false;
        if (isPlayerMode()) {
            if (socialPlayerBody == null || !socialPlayerBody.isAlive() || socialPlayerBody.isRemoved()
                    || socialPlayerBody.level() != viewer.level()
                    || viewer.distanceToSqr(socialPlayerBody) > 64.0D) return false;
            if (!(viewer instanceof ServerPlayer server)) return true;
            ServerPlayer recipient = server.server.getPlayerList().getPlayer(socialPlayerId);
            return recipient != null && net.parkabird.changedsynergy.ai.PlayerSocialService.canInteract(server, recipient, socialPlayerBody);
        }
        if (virtualAbsorptionNegotiation) {
            return !(viewer instanceof ServerPlayer serverPlayer)
                    || InvoluntaryTransfurNegotiation
                            .canNegotiateAbsorption(serverPlayer);
        }
        if (creature == null
                || !creature.isAlive()
                || creature.level() != viewer.level()
                || (viewer instanceof ServerPlayer server ? net.parkabird.changedsynergy.compat.TrueTransfurCompat.interactionBody(server) : viewer).distanceToSqr(creature) > 64.0D) {
            return false;
        }
        return !(viewer instanceof ServerPlayer serverPlayer)
                || (negotiation
                        ? InvoluntaryTransfurNegotiation.canNegotiate(
                                serverPlayer, creature)
                        : validRelationship(creature, serverPlayer, bonded));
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
        if (receiver == LogicalSide.SERVER && origin != null && net.parkabird.changedsynergy.compat.TrueTransfurCompat.isNonInteractive(origin)) return;
        if (receiver == LogicalSide.CLIENT) {
            if ("negotiation_state".equals(command)) {
                negotiationView = readNegotiationView(payload);
            }
            return;
        }
        if (isPlayerMode()) {
            if (origin == player && socialPlayerBody != null && stillValid(origin))
                net.parkabird.changedsynergy.ai.PlayerSocialService.act(origin, socialPlayerId, socialPlayerBody, command);
            return;
        }
        if (origin != player
                || (!virtualAbsorptionNegotiation && creature == null)
                || !stillValid(origin)
                || !(virtualAbsorptionNegotiation
                        ? InvoluntaryTransfurNegotiation
                                .canNegotiateAbsorption(origin)
                        : negotiation
                        ? InvoluntaryTransfurNegotiation.canNegotiate(
                                origin, creature)
                        : validRelationship(creature, origin, bonded))) {
            return;
        }
        if (virtualAbsorptionNegotiation) {
            if ("negotiation_forgive".equals(command)) {
                InvoluntaryTransfurNegotiation.forgive(origin, null);
                return;
            }
            Approach.fromCommand(command).ifPresent(approach ->
                    InvoluntaryTransfurNegotiation.attemptAbsorption(
                            origin, approach));
            return;
        }
        if (!negotiation && !bonded
                && (!ChangedSynergyGameRules.enabled(origin.level(), ChangedSynergyGameRules.FRIENDSHIP_SYSTEM)
                        || !RelationshipFavorService.canOpenBasicWheel(creature, origin))
                && !"social_negotiation".equals(command)
                && !"social_goodbye".equals(command)
                && !"npc_dialogue".equals(command)
                && !("social_talk".equals(command) && net.parkabird.changedsynergy.npc.NpcConversations.canOpen(creature))) {
            return;
        }
        if (!negotiation && java.util.Set.of("social_seat", "social_cancel_seat", "social_disembark").contains(command)) {
            releaseAudience(origin);
            net.parkabird.changedsynergy.ai.CompanionSeatingService.command(origin, creature, command);
            return;
        }
        if (!negotiation && "social_inventory".equals(command)) {
            if (BondedInventoryService.canAccess(origin, creature)) {
                releaseAudience(origin);
                BondedInventoryService.open(origin, creature);
            }
            return;
        }
        if (!negotiation && "social_reverse_transfur".equals(command)) {
            if (InvoluntaryTransfurNegotiation.beginBondedReversal(creature, origin)) {
                origin.closeContainer();
            }
            return;
        }
        if (!negotiation && !bonded
                && "social_voluntary_transfur".equals(command)) {
            VoluntaryBondTransfurService.select(creature, origin);
            return;
        }
        if (!negotiation && "social_friendly_transfur".equals(command)) {
            VoluntaryBondTransfurService.select(creature, origin, true);
            return;
        }
        if (!negotiation && "social_voluntary_takeover".equals(command)) {
            if (creature != null && net.parkabird.changedsynergy.ai.TakeoverService.beginVoluntaryTakeover(creature, origin)) {
                origin.closeContainer();
            }
            return;
        }
        if (!negotiation && "social_permanent_transfur".equals(command)) {
            VoluntaryBondTransfurService.executePermanent(creature, origin);
            origin.closeContainer();
            return;
        }
        if (!negotiation && "social_withdraw_token".equals(command)) {
            BondTokenService.withdraw(origin, creature.getUUID());
            origin.closeContainer();
            return;
        }
        if (!negotiation && !bonded && "social_native_bond".equals(command)) {
            NativeBondInvitationService.select(creature, origin);
            return;
        }
        if (!negotiation && "social_negotiation".equals(command)) {
            if (InvoluntaryTransfurNegotiation.canNegotiate(
                    origin, creature)) {
                releaseAudience(origin);
                InvoluntaryTransfurNegotiation.claimOpeningLine(
                        origin, creature);
                LatexSocialEvents.openNegotiationMenu(origin, creature);
            }
            return;
        }
        if (negotiation) {
            if ("negotiation_forgive".equals(command)) {
                InvoluntaryTransfurNegotiation.forgive(origin, creature);
                return;
            }
            Approach.fromCommand(command)
                    .ifPresent(approach -> InvoluntaryTransfurNegotiation.attempt(
                            origin, creature, approach));
            if (InvoluntaryTransfurNegotiation.canNegotiate(origin, creature)) {
                InvoluntaryTransfurNegotiation.view(origin).ifPresent(view -> {
                    CompoundTag sync = new CompoundTag();
                    sync.putString("command", "negotiation_state");
                    writeNegotiationView(sync, view);
                    setDirty(sync);
                });
            }
            return;
        }
        releaseAudience(origin);
        if (bonded) {
            SynergyAdvancements.grant(
                    origin, SynergyAdvancements.FIRST_CONTACT);
            SynergyAdvancements.grant(
                    origin, SynergyAdvancements.BONDED_COMPANION);
        }

        switch (command) {
            case "npc_dialogue" -> net.parkabird.changedsynergy.npc.NpcConversations.open(creature,origin);
            case "social_talk" -> {
                if(net.parkabird.changedsynergy.npc.NpcConversations.canOpen(creature)){net.parkabird.changedsynergy.npc.NpcConversations.open(creature,origin);return;}
                CreaturePersonality.rememberEncounter(creature, origin);
                creature.getNavigation().stop();
                creature.getMoveControl().setWantedPosition(creature.getX(), creature.getY(), creature.getZ(), 0.0);
                creature.setDeltaMovement(0.0, creature.getDeltaMovement().y, 0.0);
                creature.getLookControl().setLookAt(origin, 30.0F, 30.0F);
                NpcDialogue.trigger(creature, origin, conversationCue(origin));
            }
            case "social_pat" -> {
                creature.getLookControl().setLookAt(origin, 30.0F, 30.0F);
                SynergyPatService.perform(origin, creature, true);
            }
            case "social_gift" -> {
                Result result = RelationshipFavorService
                        .offerHeldRelationshipGift(creature, origin);
                if (result == Result.NO_ITEM) {
                    origin.sendSystemMessage(Component.translatable(
                            "message.changed_synergy.social.no_gift"));
                    return;
                }
                if (result == Result.COOLDOWN) {
                    BondTokenService.message(origin, "gift_cooldown", Math.max(1, (CreaturePersonality.giftCooldownRemaining(creature, origin) + 19) / 20));
                    return;
                }
                if (result == Result.NEEDS_FAMILIARITY) {
                    BondTokenService.message(origin, "first_gift_requires_care", ChangedSynergyConfig.COMMON.strangerAffectionLimit.get());
                    return;
                }
                if (result == Result.TOKEN_ACCEPTED) {
                    origin.swing(InteractionHand.MAIN_HAND, true);
                    return;
                }
                if (result == Result.UNSUITABLE) {
                    NpcDialogue.trigger(
                            creature, origin, Cue.SOCIAL_GIFT_UNSUITABLE);
                    return;
                }
                if (result == Result.CAT_ORANGE_REFUSED) {
                    NpcDialogue.trigger(
                            creature, origin, Cue.CAT_ORANGE_REFUSED);
                    return;
                }
                if (result == Result.REJECTED) {
                    NpcDialogue.trigger(
                            creature, origin, Cue.SOCIAL_GIFT_REFUSED);
                    return;
                }
                if (!result.isAccepted()) {
                    return;
                }
                LatexSocialEvents.calmTowards(creature, origin);
                creature.getNavigation().stop();
                creature.getLookControl().setLookAt(origin, 30.0F, 30.0F);
                origin.swing(InteractionHand.MAIN_HAND, true);
                NpcDialogue.trigger(
                        creature,
                        origin,
                        result == Result.ESTABLISHED || result == Result.DIET_ESTABLISHED
                                ? result == Result.DIET_ESTABLISHED ? Cue.RELATIONSHIP_DIET_ESTABLISHED : Cue.RELATIONSHIP_ESTABLISHED
                                : result == Result.DIET_EXISTING
                                ? Cue.SOCIAL_DIET_GIFT
                                : Cue.SOCIAL_GIFT);
            }
            case "social_play" -> playTogether(origin);
            case "social_follow" -> {
                if(net.parkabird.changedsynergy.npc.StoryNpcService.isNpc(creature))return;
                net.parkabird.changedsynergy.ai.CompanionSeatingService.newCommand(creature, origin);
                if (bonded) {
                    return;
                }
                if (!CreaturePersonality.canFriendFollow(creature, origin)) {
                    origin.sendSystemMessage(Component.translatable(
                            "message.changed_synergy.social.follow_requires_familiar"));
                    return;
                }
                boolean newState =
                        !CreaturePersonality.isSocialFollowing(creature, origin);
                CreaturePersonality.setSocialFollowing(creature, origin, newState);
                creature.getNavigation().stop();
                NpcDialogue.trigger(
                        creature,
                        origin,
                        newState ? Cue.SOCIAL_FOLLOW : Cue.SOCIAL_WAIT);
            }
            case "social_rest" -> sharedRest(origin);
            case "social_trade" -> ProvisionerTradeService.open(origin, creature);
            case "social_goodbye" ->
                    NpcDialogue.trigger(creature, origin, Cue.SOCIAL_GOODBYE);
            case "open_function_wheel" -> {
                if (bonded && LatexSocialMemory.isPetOwner(creature, origin)) {
                    LatexSocialEvents.openBondedPetMenu(origin, creature);
                }
            }
            default -> {
            }
        }
    }

    @Override
    public void removed(Player viewer) {
        if (viewer instanceof ServerPlayer serverPlayer) {
            releaseAudience(serverPlayer);
        }
        super.removed(viewer);
    }

    private void releaseAudience(ServerPlayer viewer) {
        if (!audienceReleased && creature != null) {
            audienceReleased = true;
            SocialAudienceGoal.end(creature, viewer);
        }
    }

    private static boolean validRelationship(
            ChangedEntity creature,
            ServerPlayer player,
            boolean bonded) {
        if (!creature.isAlive()
                || creature.isRemoved()
                || !net.parkabird.changedsynergy.ai.PlayerControlLocks.canInteract(player)
                || creature.level() != player.level()
                || net.parkabird.changedsynergy.compat.TrueTransfurCompat.interactionBody(player).distanceToSqr(creature) > 64.0D) {
            return false;
        }
        if (!bonded
                && InvoluntaryTransfurNegotiation.canNegotiate(
                        player, creature)) {
            return true;
        }
        if (!ChangedSynergyGameRules.enabled(
                player.level(), bonded
                        ? ChangedSynergyGameRules.BOND_SYSTEM
                        : ChangedSynergyGameRules.FRIENDSHIP_SYSTEM)) {
            return false;
        }
        boolean relationship = bonded
                ? LatexSocialMemory.isPetOwner(creature, player)
                : RelationshipFavorService.canOpenBasicWheel(creature, player);
        return CreatureSocialProfile.allowsSocialWheel(creature)
                && relationship;
    }

    private void sharedRest(ServerPlayer origin) {
        if (!bonded) {
            return;
        }
        long now = creature.level().getGameTime();
        if (creature.getTarget() != null || origin.getLastHurtByMob() != null) {
            origin.sendSystemMessage(Component.translatable(
                    "message.changed_synergy.social.rest_busy"));
            return;
        }
        long next = creature.getPersistentData().getLong(NEXT_SHARED_REST);
        if (next > now) {
            long seconds = Math.max(1L, (next - now + 19L) / 20L);
            origin.sendSystemMessage(Component.translatable(
                    "message.changed_synergy.social.rest_cooldown", seconds));
            return;
        }
        creature.getPersistentData().putLong(
                NEXT_SHARED_REST,
                now + CreaturePersonality.sharedRestCooldown(creature, origin));
        creature.getNavigation().stop();
        SharedRestGoal.begin(creature, origin);
        float healing = CreaturePersonality.sharedRestHealing(creature, origin);
        creature.heal(healing);
        origin.heal(healing);
        int regenerationAmplifier = CreaturePersonality.relationshipTier(
                creature, origin) == RelationshipTier.CLOSE ? 1 : 0;
        creature.addEffect(new MobEffectInstance(
                MobEffects.REGENERATION, 100, regenerationAmplifier,
                false, false, true));
        origin.addEffect(new MobEffectInstance(
                MobEffects.REGENERATION, 100, regenerationAmplifier,
                false, false, true));
        NpcDialogue.trigger(creature, origin, Cue.SOCIAL_REST);
    }

    private Cue conversationCue(ServerPlayer origin) {
        if (creature.getHealth() <= creature.getMaxHealth() * 0.4F) {
            return Cue.SOCIAL_TALK_HURT;
        }
        if (origin.getHealth() <= origin.getMaxHealth() * 0.4F) {
            return Cue.SOCIAL_TALK_PLAYER_HURT;
        }
        if (creature.level().isRainingAt(creature.blockPosition())) {
            return Cue.SOCIAL_TALK_RAIN;
        }
        if (!creature.level().isDay()) {
            return Cue.SOCIAL_TALK_NIGHT;
        }
        return switch (CreaturePersonality.relationshipTier(creature, origin)) {
            case CLOSE -> Cue.SOCIAL_TALK_CLOSE;
            case FAMILIAR -> Cue.SOCIAL_TALK_FAMILIAR;
            default -> Cue.SOCIAL_TALK_NEW;
        };
    }

    private void playTogether(ServerPlayer origin) {
        if (creature != null && (CreatureLifeMemory.role(creature) == CreatureLifeMemory.GroupRole.CHIEF
                || getRole() == CreatureLifeMemory.GroupRole.CHIEF
                || net.parkabird.changedsynergy.npc.CampDialogue.chief(creature)
                || net.parkabird.changedsynergy.ai.NaturalCampService.isStandaloneStoryNpc(creature))) return;
        if (!bonded && !CreaturePersonality.hasTrustedRelationship(creature, origin)) return;
        long remaining = CreaturePersonality.playCooldownRemaining(
                creature,
                origin,
                CreaturePersonality.socialPlayCooldown(
                        creature, origin, bonded));
        if (remaining > 0L) {
            origin.sendSystemMessage(Component.translatable(
                    "message.changed_synergy.social.play_cooldown",
                    Math.max(1L, (remaining + 19L) / 20L)));
            return;
        }
        Entity recentAttacker = origin.getLastHurtByMob();
        if (creature.getTarget() != null
                || recentAttacker != null
                        && recentAttacker.isAlive()
                        && origin.tickCount
                                - origin.getLastHurtByMobTimestamp() <= 100) {
            origin.sendSystemMessage(Component.translatable(
                    "message.changed_synergy.social.play_busy"));
            return;
        }

        int playGain = CreaturePersonality.rememberPlayedTogether(creature, origin);
        LatexSocialEvents.calmTowards(creature, origin);
        creature.getNavigation().stop();
        creature.getLookControl().setLookAt(origin, 30.0F, 30.0F);

        if (HypnosisProfile.isHypnoticCreature(creature)
                && HypnosisQteService.startFriendlyPractice(
                        creature, origin)) {
            return;
        }

        Trait trait = CreaturePersonality.has(creature, Trait.PLAYFUL) ? Trait.PLAYFUL
                : CreaturePersonality.has(creature, Trait.POLITE) ? Trait.POLITE : CreaturePersonality.dominantTrait(creature);
        if (tryFriendlyHug(origin, trait)) {
            if (playGain > 0 && creature.level() instanceof ServerLevel level) {
                level.sendParticles(
                        ParticleTypes.HEART,
                        creature.getX(),
                        creature.getY(0.8D),
                        creature.getZ(),
                        4,
                        0.22D,
                        0.28D,
                        0.22D,
                        0.02D);
            }
            NpcDialogue.trigger(
                    creature,
                    origin,
                    bonded
                            ? Cue.SOCIAL_PLAY_HUG_BONDED
                            : Cue.SOCIAL_PLAY_HUG_FRIEND);
            return;
        }

        if (net.parkabird.changedsynergy.ai.CreaturePeerInteractionService.invitePlayer(creature, origin)) return;

        double currentAngle = Math.atan2(
                creature.getZ() - origin.getZ(),
                creature.getX() - origin.getX());
        double turn = creature.getRandom().nextBoolean() ? 1.15D : -1.15D;
        double radius = switch (trait) {
            case CAUTIOUS, SENSITIVE -> 2.6D;
            case CALM, POLITE -> 2.2D;
            default -> 1.8D;
        };
        double angle = currentAngle + turn;
        double speed = switch (trait) {
            case COMPETITIVE, PLAYFUL, SHOW_OFF -> 1.05D;
            case CAUTIOUS, CALM -> 0.72D;
            default -> 0.85D;
        };
        creature.getNavigation().moveTo(
                origin.getX() + Math.cos(angle) * radius,
                origin.getY(),
                origin.getZ() + Math.sin(angle) * radius,
                speed);
        if (trait == Trait.PLAYFUL
                || trait == Trait.COMPETITIVE
                || trait == Trait.SHOW_OFF) {
            creature.getJumpControl().jump();
        }
        if (playGain > 0 && creature.level() instanceof ServerLevel level) {
            level.sendParticles(
                    ParticleTypes.HAPPY_VILLAGER,
                    creature.getX(),
                    creature.getY(0.7D),
                    creature.getZ(),
                    5,
                    0.28D,
                    0.2D,
                    0.28D,
                    0.02D);
        }
        NpcDialogue.trigger(creature, origin, Cue.SOCIAL_PLAY);
    }

    private boolean tryFriendlyHug(ServerPlayer origin, Trait trait) {
        if (creature.distanceToSqr(origin) > 3.0D * 3.0D) {
            return false;
        }

        double chance = bonded ? 0.27D : 0.17D;
        if (CreaturePersonality.relationshipTier(
                creature, origin) == RelationshipTier.CLOSE) {
            chance += 0.08D;
        }
        chance += switch (trait) {
            case PLAYFUL -> 0.14D;
            case PROTECTIVE -> 0.09D;
            case SHOW_OFF, CURIOUS -> 0.05D;
            case CAUTIOUS, SENSITIVE -> -0.07D;
            default -> 0.0D;
        };
        if (CreatureSocialProfile.isJuvenile(creature)) {
            chance += 0.10D;
        }
        chance = Math.max(0.08D, Math.min(0.50D, chance));
        if (creature.getRandom().nextDouble() >= chance) {
            return false;
        }

        int duration = 140 + creature.getRandom().nextInt(41);
        if (CreatureSocialProfile.isJuvenile(creature)) {
            duration += 6;
        }
        return CreatureGrabService.tryStartSocialHug(
                creature, origin, duration);
    }

    /** Writes the complete relationship card beside the wheel in one packet. */
    public static void writeOpeningData(
            FriendlyByteBuf buffer,
            ServerPlayer player,
            ChangedEntity creature,
            boolean bonded) {
        writeOpeningData(buffer, player, creature, bonded, false);
    }

    public static void writeOpeningData(
            FriendlyByteBuf buffer,
            ServerPlayer player,
            ChangedEntity creature,
            boolean bonded,
            boolean negotiation) {
        buffer.writeVarInt(creature.getId());
        buffer.writeBoolean(bonded
                ? LatexSocialMemory.isFollowingOwner(creature)
                : CreaturePersonality.isSocialFollowing(creature, player));
        buffer.writeVarInt(CreaturePersonality.familiarity(creature, player));
        buffer.writeVarInt(
                CreaturePersonality.relationshipTier(creature, player).ordinal());
        buffer.writeVarInt(CreaturePersonality.dominantTrait(creature).ordinal());
        buffer.writeVarInt(HumanIntent.of(creature).ordinal());
        buffer.writeBoolean(LatexSocialMemory.isOrganic(creature));
        buffer.writeBoolean(bonded);
        buffer.writeBoolean(negotiation);
        buffer.writeBoolean(false);
        if (negotiation) {
            writeNegotiationView(
                    buffer,
                    InvoluntaryTransfurNegotiation.view(player).orElse(
                             new View(
                                     Mode.ASSIMILATION,
                                     Reason.COMPANION_SEEKING,
                                     0, 1, 0, 0, false,
                                     false, false)));
        }
        buffer.writeBoolean(!negotiation
                && InvoluntaryTransfurNegotiation.canNegotiate(
                        player, creature));
        buffer.writeBoolean(CreaturePersonality.hasTrustedRelationship(
                creature, player));
        buffer.writeBoolean(!bonded
                && !negotiation
                && VoluntaryBondTransfurService.canOffer(creature, player));
        buffer.writeBoolean(!bonded && !negotiation
                && NativeBondInvitationService.canOffer(creature, player));
        buffer.writeBoolean(negotiation
                && InvoluntaryTransfurNegotiation.canOfferFoodBribe(
                        player, creature));
        buffer.writeBoolean(negotiation
                && InvoluntaryTransfurNegotiation.usesFelineFoodBribe(
                        player, creature));
        buffer.writeBoolean(!negotiation
                && ProvisionerTradeService.canOpen(creature, player));
        PanelData.of(creature, player).write(buffer);
        buffer.writeBoolean(false);
        buffer.writeNbt(progression(creature, player));
    }

    /**
     * Writes an absorption negotiation that has no separate world entity yet.
     * The creature is still the body surrounding the transformed player and
     * is only materialised when both sides agree to separate.
     */
    public static void writeAbsorptionOpeningData(
            FriendlyByteBuf buffer,
            ServerPlayer player) {
        buffer.writeVarInt(player.getId());
        buffer.writeBoolean(false);
        buffer.writeVarInt(0);
        buffer.writeVarInt(RelationshipTier.STRANGER.ordinal());
        buffer.writeVarInt(InvoluntaryTransfurNegotiation
                .absorptionSourceTrait(player).ordinal());
        buffer.writeVarInt(HumanIntent.GREET.ordinal());
        buffer.writeBoolean(false);
        buffer.writeBoolean(false);
        buffer.writeBoolean(true);
        buffer.writeBoolean(true);
        writeNegotiationView(
                buffer,
                InvoluntaryTransfurNegotiation.view(player).orElse(
                         new View(
                                 Mode.ABSORPTION,
                                 Reason.HOST_SEEKING,
                                 0, 1, 0, 0, false,
                                 false, false)));
        buffer.writeBoolean(false);
        buffer.writeBoolean(false);
        buffer.writeBoolean(false);
        buffer.writeBoolean(false);
        buffer.writeBoolean(InvoluntaryTransfurNegotiation
                .canOfferFoodBribe(player, null));
        buffer.writeBoolean(InvoluntaryTransfurNegotiation
                .usesFelineFoodBribe(player, null));
        buffer.writeBoolean(false);
        PanelData.empty().write(buffer);
        buffer.writeComponent(InvoluntaryTransfurNegotiation
                .absorptionSourceName(player));
        buffer.writeNbt(InvoluntaryTransfurNegotiation
                .absorptionSourceAppearance(player));
        buffer.writeBoolean(false);
        buffer.writeNbt(new CompoundTag());
    }

    public static void writePlayerOpeningData(FriendlyByteBuf buffer, ServerPlayer viewer, ServerPlayer recipient, LivingEntity body) {
        buffer.writeVarInt(-1);
        buffer.writeBoolean(net.parkabird.changedsynergy.ai.PlayerSocialService.isFollowing(recipient.getUUID(), viewer.getUUID()));
        buffer.writeVarInt(0);
        buffer.writeVarInt(RelationshipTier.STRANGER.ordinal());
        buffer.writeVarInt(Trait.CURIOUS.ordinal());
        buffer.writeVarInt(HumanIntent.GREET.ordinal());
        // NPC organic, bond, negotiation and absorption flags, then seven capabilities.
        for (int index = 0; index < 11; index++) buffer.writeBoolean(false);
        PanelData.empty().write(buffer);
        buffer.writeBoolean(true);
        buffer.writeUUID(recipient.getUUID());
        buffer.writeComponent(recipient.getDisplayName());
        buffer.writeUtf(recipient.getGameProfile().getName(), 16);
        buffer.writeVarInt(body.getId());
        buffer.writeUUID(body.getUUID());
        buffer.writeBoolean(body instanceof ChangedEntity proxy
                && net.parkabird.changedsynergy.compat.TrueTransfurCompat.isInstinctBody(proxy));
        buffer.writeNbt(playerProgression(viewer,recipient));
    }

    private static void writeNegotiationView(
            FriendlyByteBuf buffer,
            View view) {
        buffer.writeVarInt(view.mode().ordinal());
        buffer.writeVarInt(view.reason().ordinal());
        buffer.writeVarInt(view.progress());
        buffer.writeVarInt(view.required());
        buffer.writeVarInt(view.attempts());
        buffer.writeVarInt(view.usedApproaches());
        buffer.writeBoolean(view.failed());
        buffer.writeBoolean(view.specialCompletion());
        buffer.writeBoolean(view.whiteKnightSplit());
    }

    private static View readNegotiationView(FriendlyByteBuf buffer) {
        return new View(
                enumByOrdinal(
                        Mode.values(), buffer.readVarInt(), Mode.ASSIMILATION),
                enumByOrdinal(
                        Reason.values(), buffer.readVarInt(),
                        Reason.COMPANION_SEEKING),
                buffer.readVarInt(),
                Math.max(1, buffer.readVarInt()),
                buffer.readVarInt(),
                buffer.readVarInt(),
                buffer.readBoolean(),
                buffer.readBoolean(),
                buffer.readBoolean());
    }

    private static void writeNegotiationView(
            CompoundTag tag,
            View view) {
        tag.putInt("mode", view.mode().ordinal());
        tag.putInt("reason", view.reason().ordinal());
        tag.putInt("progress", view.progress());
        tag.putInt("required", view.required());
        tag.putInt("attempts", view.attempts());
        tag.putInt("usedApproaches", view.usedApproaches());
        tag.putBoolean("failed", view.failed());
        tag.putBoolean("specialCompletion", view.specialCompletion());
        tag.putBoolean("whiteKnightSplit", view.whiteKnightSplit());
    }

    private static View readNegotiationView(CompoundTag tag) {
        return new View(
                enumByOrdinal(
                        Mode.values(), tag.getInt("mode"), Mode.ASSIMILATION),
                enumByOrdinal(
                        Reason.values(), tag.getInt("reason"),
                        Reason.COMPANION_SEEKING),
                tag.getInt("progress"),
                Math.max(1, tag.getInt("required")),
                tag.getInt("attempts"),
                tag.getInt("usedApproaches"),
                tag.getBoolean("failed"),
                tag.getBoolean("specialCompletion"),
                tag.getBoolean("whiteKnightSplit"));
    }

    public enum CommunityStorage {
        NONE,
        CONSENSUS,
        CACHE_READY,
        CACHE_MISSING
    }

    private record PanelData(
            HunterFaction faction,
            String reputationGroupTranslationKey,
            Standing standing,
            int reputation,
            GroupRole role,
            RoutineState routine,
            boolean lifeEnabled,
            int roleStat0,
            int roleStat1,
            int roleStat2,
            int encounters,
            int pats,
            int plays,
            CommunityStorage communityStorage,
            int storedItems,
            int foodDelivered,
            int materialsDelivered) {
        private static PanelData empty() {
            return new PanelData(
                    HunterFaction.LIGHT,
                    "faction.changed_synergy.light",
                    Standing.NEUTRAL,
                    0,
                    GroupRole.SCOUT,
                    RoutineState.IDLE,
                    false,
                    0, 0, 0,
                    0, 0, 0,
                    CommunityStorage.NONE,
                    0, 0, 0);
        }

        private static PanelData of(
                ChangedEntity creature,
                @Nullable ServerPlayer player) {
            HunterFaction faction = HunterFaction.of(creature);
            Standing standing = player == null
                    ? Standing.NEUTRAL
                    : FactionReputation.standing(creature, player);
            int reputation = player == null
                    ? 0 : net.parkabird.changedsynergy.ai.NaturalCampService.member(creature)?net.parkabird.changedsynergy.npc.CampMembershipService.score(creature,player):FactionReputation.score(creature, player);
            CreatureLifeMemory.Snapshot life =
                    CreatureLifeMemory.snapshot(creature);
            CreatureLifeMemory.RoleStats roleStats =
                    CreatureLifeMemory.roleStats(creature);
            MemorySummary memory = player == null
                    ? new MemorySummary(0, 0, 0)
                    : CreaturePersonality.memorySummary(creature, player);
            var community = CreatureCommunityData.snapshot(creature);
            CommunityStorage storage = community
                    .map(snapshot -> snapshot.faction() == HunterFaction.WHITE
                            ? CommunityStorage.CONSENSUS
                            : snapshot.cache().isPresent()
                                    ? CommunityStorage.CACHE_READY
                                    : CommunityStorage.CACHE_MISSING)
                    .orElse(CommunityStorage.NONE);
            return new PanelData(
                    faction,
                    FactionReputation.displayTranslationKey(creature),
                    standing,
                    reputation,
                    life.role(),
                    life.routine(),
                    CreatureLifeMemory.enabled(creature),
                    roleStats.first(),
                    roleStats.second(),
                    roleStats.third(),
                    memory.encounters(),
                    memory.pats(),
                    memory.plays(),
                    storage,
                    community.isPresent()
                            ? CreatureSettlementService.storedItemCount(creature) : 0,
                    community.map(CreatureCommunityData.Snapshot::foodDelivered)
                            .orElse(0),
                    community.map(CreatureCommunityData.Snapshot::materialsDelivered)
                            .orElse(0));
        }

        private void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(faction.ordinal());
            buffer.writeUtf(reputationGroupTranslationKey, 96);
            buffer.writeVarInt(standing.ordinal());
            buffer.writeInt(reputation);
            buffer.writeVarInt(role.ordinal());
            buffer.writeVarInt(routine.ordinal());
            buffer.writeBoolean(lifeEnabled);
            buffer.writeVarInt(roleStat0);
            buffer.writeVarInt(roleStat1);
            buffer.writeVarInt(roleStat2);
            buffer.writeVarInt(encounters);
            buffer.writeVarInt(pats);
            buffer.writeVarInt(plays);
            buffer.writeVarInt(communityStorage.ordinal());
            buffer.writeVarInt(storedItems);
            buffer.writeVarInt(foodDelivered);
            buffer.writeVarInt(materialsDelivered);
        }

        private static PanelData read(FriendlyByteBuf buffer) {
            return new PanelData(
                    enumByOrdinal(
                            HunterFaction.values(), buffer.readVarInt(),
                            HunterFaction.LIGHT),
                    buffer.readUtf(96),
                    enumByOrdinal(
                            Standing.values(), buffer.readVarInt(),
                            Standing.NEUTRAL),
                    buffer.readInt(),
                    enumByOrdinal(
                            GroupRole.values(), buffer.readVarInt(),
                            GroupRole.SCOUT),
                    enumByOrdinal(
                            RoutineState.values(), buffer.readVarInt(),
                            RoutineState.IDLE),
                    buffer.readBoolean(),
                    buffer.readVarInt(),
                    buffer.readVarInt(),
                    buffer.readVarInt(),
                    buffer.readVarInt(),
                    buffer.readVarInt(),
                    buffer.readVarInt(),
                    enumByOrdinal(
                            CommunityStorage.values(), buffer.readVarInt(),
                            CommunityStorage.NONE),
                    buffer.readVarInt(),
                    buffer.readVarInt(),
                    buffer.readVarInt());
        }
    }

    private static <T> T enumByOrdinal(T[] values, int ordinal, T fallback) {
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : fallback;
    }
}
