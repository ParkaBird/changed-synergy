package net.parkabird.changedsynergy.ai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Player-owned settings and contact index used by the relationship wheel. */
public final class PlayerRelationshipSettings {
    private static final String ROOT = "ChangedSynergyRelationshipManager";
    private static final String CONTACTS = "Contacts";
    private static final String FORMATION = "Formation";
    private static final String DAMAGE_FILTER = "DamageFilter";
    private static final String SOCIAL_SIGNAL = "SocialSignal";
    private static final int MAX_CONTACTS = 64;

    private PlayerRelationshipSettings() {
    }

    public static Formation formation(ServerPlayer player) {
        CompoundTag data = data(player);
        return data.contains(FORMATION, Tag.TAG_INT)
                ? Formation.byOrdinal(data.getInt(FORMATION))
                : Formation.STANDARD;
    }

    public static Formation cycleFormation(ServerPlayer player) {
        Formation next = formation(player).next();
        data(player).putInt(FORMATION, next.ordinal());
        return next;
    }

    public static DamageFilter damageFilter(ServerPlayer player) {
        CompoundTag settings = data(player);
        return settings.contains(DAMAGE_FILTER, Tag.TAG_INT)
                ? DamageFilter.byOrdinal(settings.getInt(DAMAGE_FILTER))
                : DamageFilter.FRIENDS;
    }

    public static DamageFilter cycleDamageFilter(ServerPlayer player) {
        DamageFilter next = damageFilter(player).next();
        data(player).putInt(DAMAGE_FILTER, next.ordinal());
        return next;
    }

    public static int nextSocialSignal(ServerPlayer player, int count) {
        int current = Math.floorMod(data(player).getInt(SOCIAL_SIGNAL), Math.max(1, count));
        data(player).putInt(SOCIAL_SIGNAL, current + 1);
        return current;
    }

    public static double bondedStartDistance(ServerPlayer player) {
        return switch (formation(player)) {
            case CLOSE -> 7.0D;
            case STANDARD -> 10.0D;
            case LOOSE -> 13.0D;
        };
    }

    public static double bondedStopDistance(ServerPlayer player) {
        return switch (formation(player)) {
            case CLOSE -> 1.8D;
            case STANDARD -> 2.0D;
            case LOOSE -> 4.0D;
        };
    }

    public static double friendStartDistance(ServerPlayer player) {
        return switch (formation(player)) {
            case CLOSE -> 7.0D;
            case STANDARD -> 9.0D;
            case LOOSE -> 12.0D;
        };
    }

    public static double friendStopDistance(ServerPlayer player) {
        return switch (formation(player)) {
            case CLOSE -> 3.0D;
            case STANDARD -> 4.5D;
            case LOOSE -> 6.5D;
        };
    }

    /** Refreshes a durable summary without making an unloaded entity artificially persistent. */
    public static void rememberContact(
            ServerPlayer player,
            ChangedEntity creature,
            boolean bonded) {
        CompoundTag contacts = contactData(player);
        String key = creature.getStringUUID();
        if (!creature.isAlive() || BondedCreatureDeathData.get(player.server)
                .isDead(player.getUUID(), creature.getUUID())) {
            contacts.remove(key);
            return;
        }
        if (!CreatureSocialProfile.allowsSynergySystems(creature)) {
            contacts.remove(key);
            return;
        }
        CompoundTag contact = contacts.contains(key, Tag.TAG_COMPOUND)
                ? contacts.getCompound(key) : new CompoundTag();
        contact.putString("Name", creature.getDisplayName().getString());
        ResourceLocation type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                .getKey(creature.getType());
        contact.putString("Type", type.toString());
        contact.putBoolean("Bonded", bonded && LatexSocialMemory.isBonded(creature, player)
                && CreatureSocialProfile.allowsPersonalRelationship(creature));
        contact.putString("CampHome",net.parkabird.changedsynergy.npc.CampLifeService.mainCamp(creature)?net.parkabird.changedsynergy.npc.StoryNpcService.homeKey(creature):"");
        contact.putString("Dimension", creature.level().dimension().location().toString());
        contact.putInt("X", creature.blockPosition().getX());
        contact.putInt("Y", creature.blockPosition().getY());
        contact.putInt("Z", creature.blockPosition().getZ());
        contact.putBoolean("PureWhiteAdapted",
                PureWhiteWolfAdaptation.isAdaptedForm(creature));
        contact.putLong("LastSeen", creature.level().getGameTime());
        contact.putInt("Familiarity", CreaturePersonality.familiarity(creature, player));
        contacts.put(key, contact);
        pruneContacts(contacts);
    }

    public static void forgetContact(ServerPlayer player, UUID creatureId) {
        contactData(player).remove(creatureId.toString());
    }

    /** True when the player's durable relationship index remembers this individual. */
    public static boolean hasRememberedContact(
            ServerPlayer player,
            UUID creatureId) {
        return contactData(player).contains(
                creatureId.toString(), Tag.TAG_COMPOUND);
    }

    /** Moves a durable relationship-card entry when Changed replaces a creature entity. */
    public static void replaceContactReference(
            ServerPlayer player,
            UUID previousId,
            UUID replacementId) {
        if (previousId.equals(replacementId)) {
            return;
        }
        CompoundTag contacts = contactData(player);
        String previousKey = previousId.toString();
        String replacementKey = replacementId.toString();
        if (contacts.contains(previousKey, Tag.TAG_COMPOUND)
                && !contacts.contains(replacementKey, Tag.TAG_COMPOUND)) {
            contacts.put(replacementKey, contacts.getCompound(previousKey).copy());
        }
        contacts.remove(previousKey);
    }

    /** Moves the card and immediately refreshes its form/name from the loaded replacement. */
    public static void replaceContactReference(
            ServerPlayer player,
            UUID previousId,
            ChangedEntity replacement,
            boolean related) {
        replaceContactReference(player, previousId, replacement.getUUID());
        if (related) {
            rememberContact(
                    player,
                    replacement,
                    LatexSocialMemory.isBonded(replacement, player)
                            || LatexSocialMemory.isPetOwner(replacement, player));
        }
    }

    /** Includes durable summaries, then overlays every currently loaded relationship. */
    public static List<Contact> contacts(ServerPlayer player) {
        Map<UUID, Contact> merged = new LinkedHashMap<>();
        CompoundTag stored = contactData(player);
        BondedCreatureDeathData deaths = BondedCreatureDeathData.get(player.server);
        CreatureMorphAliasData aliases = CreatureMorphAliasData.get(player.server);
        Map<UUID, HolderState> holders = activeHolders(player.server);
        java.util.Set<UUID> bondedIds = LatexSocialMemory.bondedCreatureUuids(player);
        for (String key : new ArrayList<>(stored.getAllKeys())) {
            try {
                UUID uuid = UUID.fromString(key);
                if (deaths.isDead(player.getUUID(), uuid)) {
                    stored.remove(key);
                    continue;
                }
                CompoundTag tag = stored.getCompound(key);
                ResourceLocation type = ResourceLocation.tryParse(
                        tag.getString("Type"));
                if (CreatureSocialProfile.isPermanentlyExcluded(type)) {
                    stored.remove(key);
                    continue;
                }
                tag.putBoolean("Bonded", bondedIds.contains(uuid));
                merged.put(uuid, Contact.fromStored(
                        player, uuid, tag, BondTokenService.reservedFor(player, uuid),
                        resolveHolder(holders, uuid, aliases)));
            } catch (IllegalArgumentException ignored) {
                stored.remove(key);
            }
        }

        for (var level : player.server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (!(entity instanceof ChangedEntity creature)
                        || !creature.isAlive()) {
                    continue;
                }
                boolean bonded = LatexSocialMemory.isBonded(creature, player)
                        && CreatureSocialProfile.allowsPersonalRelationship(creature);
                boolean related = bonded
                        || LatexSocialMemory.isPetOwner(creature, player)
                        || CreaturePersonality.hasEstablishedRelationship(creature, player);
                if (!related) {
                    continue;
                }
                rememberContact(player, creature, bonded);
                HolderState holder = resolveHolder(holders, creature.getUUID(), aliases);
                if (holder == null) {
                    holder = directSuitHolder(creature);
                }
                merged.put(creature.getUUID(), Contact.fromLoaded(
                        player, creature, bonded, holder));
            }
        }

        Comparator<Contact> order = Comparator
                .comparing(Contact::bonded).reversed()
                .thenComparing(Comparator.comparing(Contact::campmate).reversed())
                .thenComparing(Comparator.comparing(
                        (Contact contact) -> contact.loaded() || !contact.holderName().isEmpty()).reversed())
                .thenComparing(Comparator.comparing(
                        (Contact contact) -> contact.following()).reversed())
                .thenComparing(Comparator.comparingInt(Contact::familiarity).reversed())
                .thenComparing(Contact::name, String.CASE_INSENSITIVE_ORDER);
        for(var pair:PlayerFriendshipData.get(player.server).contacts(player.getUUID())) {
            UUID id=pair.other(player.getUUID());ServerPlayer peer=player.server.getPlayerList().getPlayer(id);
            var body=peer==null?null:net.parkabird.changedsynergy.compat.TrueTransfurCompat.interactionBody(peer);
            boolean loaded=peer!=null&&NativeRoleplayService.validBody(peer,body);
            merged.put(id,new Contact(id,loaded?body.getId():-1,peer==null?pair.name(id):NativeRoleplayService.name(peer).getString(),
                    "minecraft:player",loaded?body.level().dimension().location().toString():"",false,0,0,0,false,loaded,loaded&&body.level()==player.level(),
                    PlayerSocialService.isFollowing(id,player.getUUID()),false,pair.familiarity,loaded?body.getHealth():0,loaded?body.getMaxHealth():0,false,false,"",false));
        }
        return merged.values().stream()
                .sorted(order)
                .limit(MAX_CONTACTS)
                .toList();
    }

    private record HolderState(String playerName, boolean playerControls) {}

    private static Map<UUID, HolderState> activeHolders(MinecraftServer server) {
        Map<UUID, HolderState> holders = new LinkedHashMap<>();
        CreatureMorphAliasData aliases = CreatureMorphAliasData.get(server);
        var npcStore = net.parkabird.changedsynergy.npc.StoryNpcData.get(server);
        for (CompoundTag record : npcStore.records.values()) {
            if (!record.hasUUID("AbsorbedBy") || !record.hasUUID("Actor")) {
                continue;
            }
            UUID absorbedBy = record.getUUID("AbsorbedBy");
            ServerPlayer online = server.getPlayerList().getPlayer(absorbedBy);
            String holderName = online != null
                    ? NativeRoleplayService.name(online).getString()
                    : server.getProfileCache() == null ? ""
                            : server.getProfileCache().get(absorbedBy)
                                    .map(com.mojang.authlib.GameProfile::getName).orElse("");
            if (!holderName.isEmpty()) {
                recordHolder(holders, record.getUUID("Actor"), aliases, new HolderState(holderName, true));
            }
        }
        for (ServerPlayer holder : server.getPlayerList().getPlayers()) {
            String name = NativeRoleplayService.name(holder).getString();
            UUID absorbed = InvoluntaryTransfurNegotiation.absorbedSourceUuid(holder);
            if (absorbed != null) {
                recordHolder(holders, absorbed, aliases, new HolderState(name, true));
            }
            String storyKey = InvoluntaryTransfurNegotiation.absorbedStoryNpcKey(holder);
            if (!storyKey.isEmpty()) {
                CompoundTag npcRecord = npcStore.records.get(storyKey);
                if (npcRecord != null && npcRecord.hasUUID("Actor")) {
                    recordHolder(holders, npcRecord.getUUID("Actor"), aliases, new HolderState(name, true));
                }
            }
            ChangedEntity takeoverCarrier = TakeoverService.controllingCarrier(holder);
            if (takeoverCarrier != null) {
                recordHolder(holders, takeoverCarrier.getUUID(), aliases,
                        new HolderState(name, TakeoverService.playerHasControl(holder)));
            }
            var grabber = net.ltxprogrammer.changed.ability.GrabEntityAbility.getGrabber(holder);
            if (grabber != null && grabber.getEntity() instanceof ChangedEntity carrier) {
                var grab = grabber.getAbilityInstanceSafe(
                        net.ltxprogrammer.changed.init.ChangedAbilities.GRAB_ENTITY_ABILITY.get()).orElse(null);
                if (grab != null && grab.grabbedEntity == holder && grab.suited) {
                    boolean playerControls = grab.grabbedHasControl
                            || BondedSuitService.getSuitController(carrier) == holder;
                    recordHolder(holders, carrier.getUUID(), aliases,
                            new HolderState(name, playerControls));
                }
            }
        }
        return holders;
    }

    private static void recordHolder(
            Map<UUID, HolderState> holders,
            UUID entityId,
            CreatureMorphAliasData aliases,
            HolderState state) {
        holders.put(entityId, state);
        UUID resolved = aliases.resolveAlias(entityId);
        if (!resolved.equals(entityId)) {
            holders.put(resolved, state);
        }
    }

    @Nullable
    private static HolderState resolveHolder(
            Map<UUID, HolderState> holders,
            UUID entityId,
            CreatureMorphAliasData aliases) {
        HolderState direct = holders.get(entityId);
        if (direct != null) {
            return direct;
        }
        UUID resolved = aliases.resolveAlias(entityId);
        return resolved.equals(entityId) ? null : holders.get(resolved);
    }

    @Nullable
    private static HolderState directSuitHolder(ChangedEntity creature) {
        var grab = BondedSuitService.ability(creature);
        if (grab == null || !grab.suited || !(grab.grabbedEntity instanceof ServerPlayer holder)) {
            return null;
        }
        boolean playerControls = grab.grabbedHasControl
                || BondedSuitService.getSuitController(creature) == holder;
        return new HolderState(NativeRoleplayService.name(holder).getString(), playerControls);
    }

    @Nullable
    public static ChangedEntity findLoaded(ServerPlayer player, UUID uuid) {
        uuid = CreatureMorphAliasData.get(player.server).resolveAlias(uuid);
        if (BondedCreatureDeathData.get(player.server).isDead(player.getUUID(), uuid)) {
            forgetContact(player, uuid);
            return null;
        }
        for (var level : player.server.getAllLevels()) {
            Entity entity = level.getEntity(uuid);
            if (entity instanceof ChangedEntity creature
                    && creature.isAlive()
                    && CreatureSocialProfile.allowsSynergySystems(creature)) {
                return creature;
            }
        }
        return null;
    }

    public static List<ChangedEntity> loadedRelated(ServerPlayer player) {
        List<ChangedEntity> result = new ArrayList<>();
        for (var level : player.server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof ChangedEntity creature
                        && creature.isAlive()
                        && (LatexSocialMemory.isOwnedOrBonded(creature, player)
                                || CreaturePersonality.hasTrustedRelationship(creature, player))) {
                    result.add(creature);
                }
            }
        }
        return result;
    }

    public static List<ChangedEntity> nearbyRelated(ServerPlayer player, Entity origin, double radius) {
        double radiusSqr = radius * radius;
        return origin.level().getEntitiesOfClass(
                ChangedEntity.class,
                origin.getBoundingBox().inflate(radius),
                creature -> creature.isAlive()
                        && creature.distanceToSqr(origin) <= radiusSqr
                        && (LatexSocialMemory.isOwnedOrBonded(creature, player)
                                || CreaturePersonality.hasTrustedRelationship(creature, player)));
    }

    /** Shared by invitations and combat recovery, even when the follow goal cannot run. */
    public static void recallFollowingContact(ServerPlayer player, ChangedEntity creature) {
        var body = net.parkabird.changedsynergy.compat.TrueTransfurCompat.interactionBody(player);
        boolean bonded = LatexSocialMemory.isPetOwner(creature, player) || LatexSocialMemory.isBonded(creature, player);
        if (!creature.isAlive() || !player.isAlive() || !body.isAlive() || body.isRemoved() || player.isSpectator()
                || body == player && net.parkabird.changedsynergy.compat.TrueTransfurCompat.isInstinctShell(player)
                || creature.level() != body.level() || creature.isNoAi() || creature.isSleeping()
                || creature.isPassenger() || creature.isVehicle() || creature.isLeashed()
                || net.ltxprogrammer.changed.ability.GrabEntityAbility.getGrabber(creature) != null
                || CreatureGrabService.isGrabberBusy(creature)
                || HypnosisQteService.getActiveVictim(creature) != null
                || BondedSuitService.ability(creature) != null && BondedSuitService.ability(creature).grabbedEntity != null
                || !bonded && LatexSocialMemory.isProvoked(creature, player)
                || !(bonded ? LatexSocialMemory.isFollowingOwner(creature) : CreaturePersonality.isSocialFollowing(creature, player))
                || creature.distanceToSqr(body) < 24 * 24) return;
        boolean crew = false;
        if (PlayerOutpostService.assigned(creature)) {
            var home = PlayerOutpostData.get(player.server).byMember(creature.getUUID()).orElse(null);
            var member = home == null ? null : home.members.get(creature.getUUID());
            if (member == null || member.role != PlayerOutpostData.Role.CREW) return;
            crew = true;
        }
        if (!bonded && !crew && creature.distanceToSqr(body) < 28 * 28) return;
        LivingEntity target = creature.getTarget();
        if (BondedTeleportSafety.teleportNearOwner((net.minecraft.server.level.ServerLevel)creature.level(), creature, player)
                && target != null) {
            // Do not abandon a fight unless a safe recall actually succeeds.
            LatexSocialMemory.clearRejectedFollowingTarget(creature, target);
        }
    }

    private static void pruneContacts(CompoundTag contacts) {
        if (contacts.size() <= MAX_CONTACTS) {
            return;
        }
        List<String> keys = new ArrayList<>(contacts.getAllKeys());
        keys.sort(Comparator.comparingLong(
                key -> contacts.getCompound(key).getLong("LastSeen")));
        for (int index = 0; index < keys.size() - MAX_CONTACTS; index++) {
            contacts.remove(keys.get(index));
        }
    }

    private static CompoundTag contactData(ServerPlayer player) {
        CompoundTag data = data(player);
        if (!data.contains(CONTACTS, Tag.TAG_COMPOUND)) {
            data.put(CONTACTS, new CompoundTag());
        }
        return data.getCompound(CONTACTS);
    }

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag root = PlayerPersistentData.get(player);
        if (!root.contains(ROOT, Tag.TAG_COMPOUND)) {
            root.put(ROOT, new CompoundTag());
        }
        return root.getCompound(ROOT);
    }

    public enum Formation {
        CLOSE,
        STANDARD,
        LOOSE;

        public Formation next() {
            return values()[(ordinal() + 1) % values().length];
        }

        public String translationKey() {
            return "menu.changed_synergy.relationship.formation."
                    + name().toLowerCase(Locale.ROOT);
        }

        private static Formation byOrdinal(int ordinal) {
            return ordinal >= 0 && ordinal < values().length
                    ? values()[ordinal] : STANDARD;
        }
    }

    public enum DamageFilter {
        FRIENDS,
        ALL,
        NONE;

        public DamageFilter next() {
            return values()[(ordinal() + 1) % values().length];
        }

        public String translationKey() {
            return "menu.changed_synergy.relationship.damage_filter."
                    + name().toLowerCase(Locale.ROOT);
        }

        private static DamageFilter byOrdinal(int ordinal) {
            return ordinal >= 0 && ordinal < values().length
                    ? values()[ordinal] : FRIENDS;
        }
    }

    public record Contact(
            UUID uuid,
            int entityId,
            String name,
            String typeId,
            String dimension,
            boolean hasLastLocation,
            int lastX,
            int lastY,
            int lastZ,
            boolean bonded,
            boolean loaded,
            boolean sameDimension,
            boolean following,
            boolean pureWhiteAdapted,
            int familiarity,
            float health,
            float maxHealth,
            boolean tokenReserved,
            boolean campmate,
            String holderName,
            boolean holderControls) {
        public Contact {
            holderName = holderName == null ? "" : holderName;
        }

        public Contact(
                UUID uuid, int entityId, String name, String typeId, String dimension,
                boolean hasLastLocation, int lastX, int lastY, int lastZ,
                boolean bonded, boolean loaded, boolean sameDimension, boolean following,
                boolean pureWhiteAdapted, int familiarity, float health, float maxHealth,
                boolean tokenReserved, boolean campmate) {
            this(uuid, entityId, name, typeId, dimension, hasLastLocation, lastX, lastY, lastZ,
                    bonded, loaded, sameDimension, following, pureWhiteAdapted, familiarity,
                    health, maxHealth, tokenReserved, campmate, "", false);
        }

        private static Contact fromLoaded(
                ServerPlayer player,
                ChangedEntity creature,
                boolean bonded,
                @Nullable HolderState holder) {
            boolean following = bonded || LatexSocialMemory.isPetOwner(creature, player)
                    ? LatexSocialMemory.isFollowingOwner(creature)
                    : CreaturePersonality.isSocialFollowing(creature, player);
            return new Contact(
                    creature.getUUID(),
                    creature.getId(),
                    creature.getDisplayName().getString(),
                    net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                            .getKey(creature.getType()).toString(),
                    creature.level().dimension().location().toString(),
                    true,
                    creature.blockPosition().getX(),
                    creature.blockPosition().getY(),
                    creature.blockPosition().getZ(),
                    bonded,
                    true,
                    creature.level() == player.level(),
                    following,
                    PureWhiteWolfAdaptation.isAdaptedForm(creature),
                    CreaturePersonality.familiarity(creature, player),
                    creature.getHealth(),
                    creature.getMaxHealth(), BondTokenService.reservedFor(creature, player),
                    net.parkabird.changedsynergy.npc.CampLifeService.mainCamp(creature)&&net.parkabird.changedsynergy.npc.CampMembershipService.member(creature,player),
                    holder == null ? "" : holder.playerName(),
                    holder != null && holder.playerControls());
        }

        private static Contact fromStored(
                ServerPlayer player,
                UUID uuid,
                CompoundTag tag,
                boolean tokenReserved,
                @Nullable HolderState holder) {
            return new Contact(
                    uuid,
                    -1,
                    tag.getString("Name"),
                    tag.getString("Type"),
                    tag.getString("Dimension"),
                    tag.contains("X", Tag.TAG_INT)
                            && tag.contains("Y", Tag.TAG_INT)
                            && tag.contains("Z", Tag.TAG_INT),
                    tag.getInt("X"), tag.getInt("Y"), tag.getInt("Z"),
                    tag.getBoolean("Bonded"),
                    false,
                    false,
                    false,
                    tag.getBoolean("PureWhiteAdapted"),
                    tag.getInt("Familiarity"),
                    0.0F,
                    0.0F, tokenReserved,
                    !tag.getString("CampHome").isEmpty()&&tag.getString("CampHome").equals(net.parkabird.changedsynergy.npc.CampMembershipService.membership(player).getString("HomeKey")),
                    holder == null ? "" : holder.playerName(),
                    holder != null && holder.playerControls());
        }
    }

}
