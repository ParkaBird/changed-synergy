package net.parkabird.changedsynergy.npc;

import java.util.*;
import net.ltxprogrammer.changed.data.AccessorySlots;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.*;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.parkabird.changedsynergy.ai.*;

@Mod.EventBusSubscriber(modid="changed_synergy")
public final class StoryNpcService {
    private static int scanCursor;
    public static final String DATA="ChangedSynergyStoryNpc",BOUND="ChangedSynergyNpcEquipment";
    public static final String RETURN_AT="ChangedSynergyStoryNpcReturnAt";
    private static final String LEGACY_SUBJECT_RETURN_AT="SubjectReturnAt";
    private static final String LEGACY_NETHER_RETURN_AT="NetherResidentReturnAt";
    public static final long RETURN_DELAY=1200,CAMP_MEMBER_DELAY=3600,SMALL_CAMP_DELAY=6000;

    private record AppearancePreset(int version, net.ltxprogrammer.changed.entity.EyeStyle style,
            int leftIris, int rightIris, int sclera) {
        static AppearancePreset uniform(int version, net.ltxprogrammer.changed.entity.EyeStyle style, int iris) {
            return new AppearancePreset(version, style, iris, iris, -1);
        }
        static AppearancePreset uniform(int version, net.ltxprogrammer.changed.entity.EyeStyle style, int iris, int sclera) {
            return new AppearancePreset(version, style, iris, iris, sclera);
        }
    }

    private static final class AppearancePresets {
        static final Map<String, AppearancePreset> BY_ID = Map.ofEntries(
            Map.entry("changed_synergy:hyena_chief", AppearancePreset.uniform(4, net.ltxprogrammer.changed.entity.EyeStyle.V2, 0xB8744C)),
            Map.entry("changed_synergy:canopy_chief", AppearancePreset.uniform(3, net.ltxprogrammer.changed.entity.EyeStyle.TALL, 0x90B8C2)),
            Map.entry("changed_synergy:canopy_village_chief", AppearancePreset.uniform(3, net.ltxprogrammer.changed.entity.EyeStyle.V2, 0xC38B42, 0xFFFFFF)),
            Map.entry("changed_synergy:lab_researcher", AppearancePreset.uniform(3, net.ltxprogrammer.changed.entity.EyeStyle.V1, 0x65C98C)),
            Map.entry("changed_synergy:desert_chief", AppearancePreset.uniform(2, net.ltxprogrammer.changed.entity.EyeStyle.TALL, 0x70B7A5, 0xFFFFFF)),
            Map.entry("changed_synergy:cavern_chief", AppearancePreset.uniform(3, net.ltxprogrammer.changed.entity.EyeStyle.TALL, 0x9B6FD6)),
            Map.entry("changed_synergy:aec_chief", AppearancePreset.uniform(1, net.ltxprogrammer.changed.entity.EyeStyle.V1, 0xD98A32, 0xFFFFFF)),
            Map.entry("changed_synergy:gray_fox_chief", AppearancePreset.uniform(2, net.ltxprogrammer.changed.entity.EyeStyle.TALL, 0xD4923A)),
            Map.entry("changed_synergy:manul_chief", AppearancePreset.uniform(2, net.ltxprogrammer.changed.entity.EyeStyle.V2, 0x6B8E23)),
            Map.entry("changed_synergy:shoal_chief", AppearancePreset.uniform(3, net.ltxprogrammer.changed.entity.EyeStyle.TALL, 0x63C5E8)),
            Map.entry("changed_synergy:stiger_tailor", AppearancePreset.uniform(1, net.ltxprogrammer.changed.entity.EyeStyle.V2, 0xE3A93C)),
            Map.entry(NetherEncounterService.CRIMSON_RESIDENT_ID, new AppearancePreset(
                    1, net.ltxprogrammer.changed.entity.EyeStyle.TALL,
                    NetherEncounterService.CRIMSON_LEFT_IRIS, NetherEncounterService.CRIMSON_RIGHT_IRIS,
                    NetherEncounterService.SCLERA_COLOR)),
            Map.entry(NetherEncounterService.WARPED_RESIDENT_ID, AppearancePreset.uniform(
                    1, net.ltxprogrammer.changed.entity.EyeStyle.TALL,
                    NetherEncounterService.WARPED_IRIS, NetherEncounterService.SCLERA_COLOR)));
    }

    public static boolean pendingTransfer(ChangedEntity mob) {
        if (mob == null) return false;
        var tag = mob.getPersistentData();
        return tag.contains(RETURN_AT) || tag.contains(LEGACY_SUBJECT_RETURN_AT) || tag.contains(LEGACY_NETHER_RETURN_AT);
    }

    static long pendingReturnAt(CompoundTag tag) {
        if (tag.contains(RETURN_AT)) return tag.getLong(RETURN_AT);
        if (tag.contains(LEGACY_SUBJECT_RETURN_AT)) return tag.getLong(LEGACY_SUBJECT_RETURN_AT);
        if (tag.contains(LEGACY_NETHER_RETURN_AT)) return tag.getLong(LEGACY_NETHER_RETURN_AT);
        return 0L;
    }

    static void clearReturnMarkers(CompoundTag tag) {
        tag.remove(RETURN_AT);
        tag.remove(LEGACY_SUBJECT_RETURN_AT);
        tag.remove(LEGACY_NETHER_RETURN_AT);
    }

    /** After shared-body release, walk home if nearby or cleanly transfer back to home snapshot if far away. */
    public static void scheduleReturnOrStation(ChangedEntity npc) {
        if (npc == null || !isNpc(npc) || StructureResidentGoal.migrating(npc) || !(npc.level() instanceof ServerLevel level)) return;
        boolean hasHome = npc.getPersistentData().getCompound(StructureResidentGoal.DATA).getBoolean("Resolved");
        if (!hasHome) return;
        boolean far = !NaturalCampService.inHomeDimension(npc)
                || npc.position().distanceToSqr(NaturalCampService.homeAnchor(npc)) > 32.0D * 32.0D;
        if (far) {
            npc.getPersistentData().putLong(RETURN_AT, level.getServer().overworld().getGameTime() + 60L);
        } else {
            NaturalCampService.markWantsStation(npc);
        }
    }

    static void tickPendingReturn(ChangedEntity npc, ServerLevel level) {
        long returnAt = pendingReturnAt(npc.getPersistentData());
        if (returnAt > 0L && level.getServer().overworld().getGameTime() >= returnAt
                && !npc.isPassenger() && !npc.isVehicle() && !npc.isLeashed()
                && !CreatureGrabService.isGrabberBusy(npc) && !NpcConversations.holds(npc)) {
            npc.discard();
        }
    }
    public static NpcDefinitions.Profile profile(ChangedEntity mob) {
        String explicit=mob.getPersistentData().getCompound(DATA).getString("Profile");
        var saved=NpcDefinitions.get(explicit);if(saved!=null)return saved;
        var resident=mob.getPersistentData().getCompound(StructureResidentGoal.DATA);
        String template=resident.getString("Template");
        String species=BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
        boolean legacyStigerTailor="stiger_hut".equals(template)&&"changed:latex_stiger".equals(species);
        if(!resident.getBoolean("Character")&&!legacyStigerTailor
                && !("area_zero".equals(template) && AreaZeroSubject.SPECIES.equals(species)))return null;
        return NpcDefinitions.all().stream().filter(p->p.template().equals(template)&&p.species().equals(species)).findFirst().orElse(null);
    }
    public static boolean isNpc(ChangedEntity mob){return profile(mob)!=null;}
    private static boolean isExcludedResident(ChangedEntity mob){return CreatureCommunityData.isPlayerCompanion(mob)||PlayerOutpostService.hasAssignment(mob);}
    private static boolean isAreaZeroResident(CompoundTag r){
        return "area_zero".equals(r.getString("Template"))&&r.getBoolean("Resolved")&&!r.getBoolean("Character");
    }
    private static boolean isBuiltInCampResident(ChangedEntity mob){
        var r=mob.getPersistentData().getCompound(StructureResidentGoal.DATA);
        if(mob.getUnderlyingPlayer()!=null||!r.getBoolean("Resolved"))return false;
        if(isAreaZeroResident(r))return true;
        return r.getBoolean("Camp")
                &&(CampLifeService.mainCamp(mob)||NaturalCampService.smallCamp(mob)||r.getBoolean("ReserveOnly"));
    }
    public static boolean hasBuiltInResidentRecord(ServerLevel level, String speciesId, Vec3 home, BlockPos origin) {
        String key = "resident:" + speciesId + "#" + BlockPos.containing(home.x, home.y, home.z).asLong()
                + "@" + level.dimension().location() + ":" + origin.asLong();
        var records = StoryNpcData.get(level.getServer()).records;
        if (AreaZeroSubject.SPECIES.equals(speciesId)
                && records.containsKey(AreaZeroSubject.ID + "@" + level.dimension().location() + ":" + origin.asLong())) return true;
        return records.containsKey(key);
    }
    public static boolean keepsIdentityOnDeath(ChangedEntity mob){
        if(mob==null||mob.getUnderlyingPlayer()!=null)return false;
        if(isNpc(mob))return true;
        return !key(mob).isEmpty()&&!isExcludedResident(mob);
    }
    private static String builtInKey(ChangedEntity mob,CompoundTag resident){
        String species=BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
        long spawn=BlockPos.containing(resident.getDouble("HomeX"),resident.getDouble("HomeY"),resident.getDouble("HomeZ")).asLong();
        return "resident:"+species+"#"+spawn+"@"+homeKey(mob);
    }
    private static long delay(CompoundTag record,ChangedEntity mob){
        if(!record.getString("Profile").isEmpty()||mob!=null&&isNpc(mob))return RETURN_DELAY;
        return record.getBoolean("SmallCamp")||mob!=null&&NaturalCampService.smallCamp(mob)?SMALL_CAMP_DELAY:CAMP_MEMBER_DELAY;
    }
    static CompoundTag currentRecord(StoryNpcData data, ChangedEntity mob) {
        var record = data.records.get(key(mob));
        int generation = mob.getPersistentData().getCompound(DATA).getInt("Generation");
        return record != null && StoryNpcData.matchesActor(record, generation, mob.getUUID()) ? record : null;
    }

    private static void retire(MinecraftServer server,ChangedEntity mob){
        if(profile(mob)!=null)return;
        String key=key(mob);
        if(!key.isEmpty()){
            var data=StoryNpcData.get(server);
            if (currentRecord(data, mob) != null) {
                data.records.remove(key);
                data.setDirty();
            }
            mob.getPersistentData().remove(DATA);
        }
        AccessorySlots.getForEntity(mob).ifPresent(slots->slots.getSlotTypes().toList().forEach(slot->slots.getItem(slot).ifPresent(stack->{
            if(bound(stack)){var copy=stack.copy();copy.getTag().remove(BOUND);if(copy.getTag().isEmpty())copy.setTag(null);slots.setItem(slot,copy);}
        })));
    }
    private static void equipMissingProfileGear(ChangedEntity mob,Collection<String> ids){
        if(ids.isEmpty())return;
        net.ltxprogrammer.changed.entity.AccessoryEntities.INSTANCE.forceReloadAccessories(mob);
        AccessorySlots.getForEntity(mob).ifPresent(slots->{
            for(String itemId:ids){
                var parsed=ResourceLocation.tryParse(itemId);
                if(parsed==null||!BuiltInRegistries.ITEM.containsKey(parsed))continue;
                var item=BuiltInRegistries.ITEM.get(parsed);
                if(!AccessorySlots.isWearing(mob,s->s.is(item)))slots.quickMoveStack(new ItemStack(item));
            }
        });
    }
    private static void bindEquipment(ChangedEntity mob,String key,Collection<String> ids){
        if(ids.isEmpty())return;
        AccessorySlots.getForEntity(mob).ifPresent(slots->slots.getSlotTypes().toList().forEach(slot->slots.getItem(slot).ifPresent(stack->{
            if(!bound(stack)&&ids.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())){
                var copy=stack.copy();copy.getOrCreateTag().putString(BOUND,key);slots.setItem(slot,copy);
            }
        })));
    }
    public static String key(ChangedEntity mob){return mob.getPersistentData().getCompound(DATA).getString("Key");}
    public static String resolveTrackingKey(ChangedEntity mob) {
        if (mob == null || mob.getUnderlyingPlayer() != null) return "";
        String explicit = mob.getPersistentData().getCompound(DATA).getString("Key");
        if (!explicit.isEmpty()) return explicit;
        var profile = profile(mob);
        var resident = mob.getPersistentData().getCompound(StructureResidentGoal.DATA);
        if (!resident.getBoolean("Resolved")) return "";
        if (profile != null) return profile.id() + "@" + homeKey(mob);
        if (!isExcludedResident(mob) && isBuiltInCampResident(mob)) return builtInKey(mob, resident);
        return "";
    }
    public static String homeKey(ChangedEntity mob) {
        var r=mob.getPersistentData().getCompound(StructureResidentGoal.DATA);
        if(!r.getString("Dimension").isEmpty())return r.getString("Dimension")+":"+BlockPos.containing(r.getDouble("MinX"),r.getDouble("MinY"),r.getDouble("MinZ")).asLong();
        String key=mob.getPersistentData().getCompound(DATA).getString("Key");
        if(key.contains("@"))return key.substring(key.indexOf('@')+1);
        return mob.level().dimension().location()+":"+BlockPos.containing(r.getDouble("MinX"),r.getDouble("MinY"),r.getDouble("MinZ")).asLong();
    }
    public static ChangedEntity actor(MinecraftServer server,CompoundTag record) {
        if(!record.hasUUID("Actor"))return null;
        for(var level:server.getAllLevels())if(level.getEntity(record.getUUID("Actor")) instanceof ChangedEntity mob && mob.isAlive())return mob;
        return null;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void join(EntityJoinLevelEvent event) {
        if(!(event.getLevel() instanceof ServerLevel level)||!(event.getEntity() instanceof ChangedEntity mob))return;
        var profile=profile(mob);
        var resident = mob.getPersistentData().getCompound(StructureResidentGoal.DATA);
        if (mob.getUnderlyingPlayer() != null || profile == null && resident.isEmpty()) return;
        if (!resident.isEmpty() && !resident.getBoolean("Resolved")) StructureResidentGoal.installOnJoin(mob);
        if (profile == null) {
            if (isExcludedResident(mob)) { retire(level.getServer(), mob); return; }
            if (!isBuiltInCampResident(mob)) return;
        } else if (!resident.getBoolean("Resolved")) {
            registerCustomNpc(level, mob, profile, false);
            return;
        }
        if (!registerResident(level, mob, resident, profile)) {
            event.setCanceled(true);
            mob.discard();
        }
    }

    private static boolean registerResident(ServerLevel level, ChangedEntity mob, CompoundTag resident, NpcDefinitions.Profile profile) {
        var tag = mob.getPersistentData().getCompound(DATA);
        String key = tag.getString("Key");
        if (key.isEmpty() || profile != null && AreaZeroSubject.ID.equals(profile.id()) && key.startsWith("resident:")) {
            key = profile != null ? profile.id() + "@" + homeKey(mob) : builtInKey(mob, resident);
        }
        var store = StoryNpcData.get(level.getServer());
        var record = store.records.get(key);
        if (record != null && !StoryNpcData.matchesActor(record, tag.getInt("Generation"), mob.getUUID())) return false;
        if (profile != null) tag.putString("Profile", profile.id());
        tag.putString("Key", key);
        mob.getPersistentData().put(DATA, tag);
        if (profile != null) {
            applyProfileMetadata(mob, profile, key, tag, true);
            installConversationGoal(mob);
        } else if (tag.getInt("BoundOutfitVersion") < 1) {
            var outfits = new HashSet<String>();
            for (String field : List.of("Outfit", "NeckOutfit", "LegsOutfit")) {
                String item = resident.getString(field);
                if (!item.isEmpty()) outfits.add(item);
            }
            bindEquipment(mob, key, outfits);
            if (outfits.isEmpty() || resident.getBoolean("OutfitApplied")
                    || resident.getBoolean("NeckOutfitApplied") || resident.getBoolean("LegsOutfitApplied")) {
                tag.putInt("BoundOutfitVersion", 1);
            }
        }
        // Keep the existing identity when upgrading the Canopy Village dragonfly's station.
        boolean updateHome = record == null || ("canopy_village".equals(resident.getString("Template"))
                && "walkway".equals(resident.getString("DialogueRole")) && !resident.getBoolean("Character"));
        if (record == null) {
            record = new CompoundTag();
            record.putString("Key", key);
            String homeDimension = resident.getString("Dimension");
            record.putString("Dimension", homeDimension.isEmpty() ? level.dimension().location().toString() : homeDimension);
            record.putString("HomeKey", homeKey(mob));
            if (profile != null) record.putString("Profile", profile.id());
            else {
                record.putBoolean("Resident", true);
                record.putBoolean("SmallCamp", NaturalCampService.smallCamp(mob) || isAreaZeroResident(resident)
                        || !CampLifeService.mainCamp(mob) && resident.getBoolean("ReserveOnly"));
            }
            for (String axis : List.of("X", "Y", "Z")) {
                record.putDouble("Min" + axis, resident.getDouble("Min" + axis));
                record.putDouble("Max" + axis, resident.getDouble("Max" + axis));
            }
            store.records.put(key, record);
        }
        if (updateHome) {
            for (String axis : List.of("X", "Y", "Z")) {
                record.putDouble("Home" + axis, resident.getDouble("Home" + axis));
            }
        }
        record.putInt("Generation", tag.getInt("Generation"));
        markPresent(store, mob, record);
        return true;
    }

    private static void markPresent(StoryNpcData store, ChangedEntity mob, CompoundTag record) {
        record.putUUID("Actor", mob.getUUID());
        record.putLong("Due", 0);
        record.putBoolean("ConfirmedGone", false);
        snapshot(mob, record);
        store.setDirty();
    }

    /** The terrain pass adopts already loaded, unassigned occupants. Never replace another actor. */
    public static void trackBuiltInResident(ChangedEntity mob) {
        if (!(mob.level() instanceof ServerLevel level) || mob.getUnderlyingPlayer() != null || isExcludedResident(mob)) return;
        var resident = mob.getPersistentData().getCompound(StructureResidentGoal.DATA);
        if (!resident.getBoolean("Resolved")) return;
        var profile = profile(mob);
        if (profile == null && !isBuiltInCampResident(mob)) return;
        StructureResidentGoal.installOnJoin(mob);
        registerResident(level, mob, resident, profile);
    }

    public static void applyProfileToEntity(ChangedEntity mob, NpcDefinitions.Profile profile) {
        if (mob != null && profile != null && mob.level() instanceof ServerLevel level) {
            registerCustomNpc(level, mob, profile, true);
        }
    }

    private static void registerCustomNpc(ServerLevel level, ChangedEntity mob, NpcDefinitions.Profile profile, boolean reapply) {
        var tag = mob.getPersistentData().getCompound(DATA);
        String key = tag.getString("Key");
        if (key.isEmpty()) key = profile.id() + "@custom:" + mob.getUUID();
        tag.putString("Profile", profile.id());
        tag.putString("Key", key);
        if (reapply) {
            tag.remove("PresetVersion");
            tag.remove("NameVersion");
        }
        mob.getPersistentData().put(DATA, tag);
        applyProfileMetadata(mob, profile, key, tag, false);
        installConversationGoal(mob);
        mob.setPersistenceRequired();
        var store = StoryNpcData.get(level.getServer());
        var record = store.records.get(key);
        if (record == null) {
            record = new CompoundTag();
            record.putString("Key", key);
            record.putBoolean("Custom", !mob.getPersistentData().getCompound(StructureResidentGoal.DATA).getBoolean("Resolved"));
            record.putString("Dimension", level.dimension().location().toString());
            store.records.put(key, record);
        }
        record.putString("Profile", profile.id());
        markPresent(store, mob, record);
    }

    public static boolean clearCustomProfile(ChangedEntity mob) {
        if (mob == null || !(mob.level() instanceof ServerLevel level)) {
            return false;
        }
        var tag = mob.getPersistentData().getCompound(DATA);
        if (tag.isEmpty()) {
            return false;
        }
        String key = tag.getString("Key");
        if (!key.isEmpty()) {
            var store = StoryNpcData.get(level.getServer());
            var record = store.records.get(key);
            if (record != null && !record.getBoolean("Custom")) {
                return false;
            }
            if (record != null) {
                store.records.remove(key);
                store.setDirty();
            }
        }
        mob.getPersistentData().remove(DATA);
        return true;
    }

    private static void applyProfileMetadata(
            ChangedEntity mob,
            NpcDefinitions.Profile profile,
            String key,
            CompoundTag tag,
            boolean builtInPreset) {
        if (profile.chief() && CreatureLifeMemory.role(mob) != CreatureLifeMemory.GroupRole.CHIEF) {
            CreatureLifeMemory.setRole(mob, CreatureLifeMemory.GroupRole.CHIEF);
        }
        if (tag.getInt("NameVersion") < 1) {
            if (!profile.name().isEmpty()) {
                mob.setCustomName(net.minecraft.network.chat.Component.translatable(profile.name()));
            } else {
                mob.setCustomName(net.minecraft.network.chat.Component.translatable("npc." + profile.id().replace(':', '.') + ".title"));
            }
            tag.putInt("NameVersion", 1);
        }
        var preset = AppearancePresets.BY_ID.get(profile.id());
        int presetVersion = preset != null ? preset.version() : 1;
        if (tag.getInt("PresetVersion") < presetVersion) {
            CreaturePersonality.setNpcPreset(mob, CreaturePersonality.Trait.valueOf(profile.trait()));
            CreatureLifeMemory.setRole(mob, profile.chief()
                    ? CreatureLifeMemory.GroupRole.CHIEF
                    : CreatureLifeMemory.GroupRole.WANDERER);
            if (preset != null) {
                var eyes = new net.ltxprogrammer.changed.entity.BasicPlayerInfo();
                eyes.copyFrom(mob.getBasicPlayerInfo());
                eyes.setEyeStyle(preset.style());
                if (preset.sclera() >= 0) {
                    eyes.setScleraColor(net.ltxprogrammer.changed.util.Color3.fromInt(preset.sclera()));
                }
                eyes.setLeftIrisColor(net.ltxprogrammer.changed.util.Color3.fromInt(preset.leftIris()));
                eyes.setRightIrisColor(net.ltxprogrammer.changed.util.Color3.fromInt(preset.rightIris()));
                mob.getEntityData().set(net.parkabird.changedsynergy.mixin.ChangedEntityAccess.changedSynergy$appearanceData(), eyes);
            }
            if (NetherEncounterService.isNetherProfileId(profile.id())) {
                NetherEncounterService.applyArmor(mob, profile, key);
            }
            equipMissingProfileGear(mob, profile.equipment());
            bindEquipment(mob, key, profile.equipment());
            tag.putInt("PresetVersion", presetVersion);
        } else if (NetherEncounterService.CRIMSON_RESIDENT_ID.equals(profile.id())) {
            NetherEncounterService.ensureBoundGoldenChestplate(mob, key);
        }
    }
    static void snapshot(ChangedEntity mob,CompoundTag record) {
        var saved=new CompoundTag();mob.saveWithoutId(saved);saved.putString("id",BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString());
        record.put("Snapshot",saved);record.putLong("LastPos",mob.blockPosition().asLong());record.putString("LastDimension",mob.level().dimension().location().toString());
    }
    @SubscribeEvent public static void living(LivingEvent.LivingTickEvent event) {
        if(!(event.getEntity() instanceof ChangedEntity mob)||!(mob.level() instanceof ServerLevel level)||key(mob).isEmpty())return;
        if (pendingTransfer(mob)) {
            tickPendingReturn(mob, level);
            if (mob.isRemoved()) return;
        }
        if (AreaZeroSubject.isSubject(mob)) {
            AreaZeroSubject.tick(mob, level);
            if (mob.isRemoved()) return;
        }
        if(mob.tickCount%200==Math.floorMod(mob.getId(),200)) {
            if(isExcludedResident(mob)){retire(level.getServer(),mob);return;}
            var data = StoryNpcData.get(level.getServer());
            var record = currentRecord(data, mob);
            if (record != null && mob.isAlive()) markPresent(data, mob, record);
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void death(LivingDeathEvent event) {
        if(!event.isCanceled() && event.getEntity() instanceof ChangedEntity mob && mob.level() instanceof ServerLevel level && !key(mob).isEmpty()) {
            if(isExcludedResident(mob)){retire(level.getServer(),mob);return;}
            var data = StoryNpcData.get(level.getServer());
            var record = currentRecord(data, mob);
            if (record == null) return;
            NpcRelocation.died(data, record, mob);
            snapshot(mob,record);record.putLong("Due",level.getServer().overworld().getGameTime()+delay(record,mob));record.putBoolean("ConfirmedGone",true);data.setDirty();
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void drops(LivingDropsEvent event) {
        if(!(event.getEntity() instanceof ChangedEntity mob)||!(mob.level() instanceof ServerLevel level)||key(mob).isEmpty())return;
        event.getDrops().removeIf(drop->bound(drop.getItem()));
        var data = StoryNpcData.get(level.getServer());
        var record = currentRecord(data, mob);
        // Curios may already have cleared the dying entity's clothing inventory.
        if(record!=null){stripDroppedItems(record.getCompound("Snapshot"));data.setDirty();}
    }
    public static boolean bound(ItemStack stack){return stack.hasTag()&&stack.getTag().contains(BOUND);}
    private static void stripDroppedItems(Tag value) {
        if(value instanceof CompoundTag tag) {
            if(tag.contains("Count")&&tag.contains("id")&&!tag.getCompound("tag").contains(BOUND)){for(String key:new ArrayList<>(tag.getAllKeys()))tag.remove(key);return;}
            for(var child:tag.getAllKeys().stream().toList())stripDroppedItems(tag.get(child));
        }else if(value instanceof ListTag list)for(var child:list)stripDroppedItems(child);
    }
    @SubscribeEvent public static void leave(EntityLeaveLevelEvent event) {
        if(!(event.getEntity() instanceof ChangedEntity mob)||!(event.getLevel() instanceof ServerLevel level)||key(mob).isEmpty())return;
        var reason=mob.getRemovalReason();
        if(isExcludedResident(mob)){if(reason!=null&&reason.shouldDestroy())retire(level.getServer(),mob);return;}
        var data = StoryNpcData.get(level.getServer());
        var record = currentRecord(data, mob);
        if (record == null) return;
        // Sharing removes the actor without killing it. Keep its inventory in the recovery snapshot.
        if (isNpc(mob) && record.hasUUID("AbsorbedBy")) {
            snapshot(mob, record);
            data.setDirty();
            return;
        }
        // A distant release is a transfer of the existing snapshot, even if the guest unloads first.
        if (isNpc(mob) && pendingTransfer(mob)
                && (reason == Entity.RemovalReason.DISCARDED || reason == Entity.RemovalReason.UNLOADED_TO_CHUNK)
                && record.hasUUID("Actor") && record.getUUID("Actor").equals(mob.getUUID())) {
            snapshot(mob, record);
            var saved = record.getCompound("Snapshot").getCompound("ForgeData");
            long returnAt = pendingReturnAt(mob.getPersistentData());
            clearReturnMarkers(saved);
            record.putLong("Due", Math.max(1, returnAt));
            record.putBoolean("ConfirmedGone", true);
            // Invalidate the unloaded copy before it can rejoin, even while home is unloaded.
            record.putInt("Generation", record.getInt("Generation") + 1);
            data.setDirty();
            return;
        }
        if(reason==null||reason==Entity.RemovalReason.UNLOADED_TO_CHUNK||reason==Entity.RemovalReason.UNLOADED_WITH_PLAYER||reason==Entity.RemovalReason.CHANGED_DIMENSION){snapshot(mob,record);data.setDirty();return;}
        if(record.getLong("Due")==0){snapshot(mob,record);record.putLong("Due",level.getServer().overworld().getGameTime()+delay(record,mob));stripDroppedItems(record.getCompound("Snapshot"));}
        if(reason.shouldDestroy())record.putBoolean("ConfirmedGone",true);
        data.setDirty();
    }
    @SubscribeEvent public static void serverTick(TickEvent.ServerTickEvent event) {
        if(event.phase!=TickEvent.Phase.END)return;var server=event.getServer();long now=server.overworld().getGameTime();
        NpcConversations.tick(server);
        if(now%20!=0)return;
        var data=StoryNpcData.get(server);
        if (!data.relocations.isEmpty() || !data.notifiedVisitors.isEmpty()) NpcRelocation.tick(server, data);
        var records=new ArrayList<>(data.records.values());
        int batch=Math.min(records.size(),Math.max(16,(records.size()+3)/4));
        for(int checked=0;checked<batch;checked++) {
            var record=records.get(Math.floorMod(scanCursor++,records.size()));
            if(record.getBoolean("Custom") || record.getBoolean("Moving"))continue;
            if(actor(server,record)!=null){if(record.getLong("Due")!=0||record.getBoolean("ConfirmedGone")){record.putLong("Due",0);record.putBoolean("ConfirmedGone",false);data.setDirty();}continue;}
            if(record.hasUUID("AbsorbedBy")){
                var holder=server.getPlayerList().getPlayer(record.getUUID("AbsorbedBy"));
                if(holder!=null&&!InvoluntaryTransfurNegotiation.holdsStoryNpcKey(holder,record.getString("Key"))){
                    record.remove("AbsorbedBy");data.setDirty();
                }else continue;
            }
            long due = record.getLong("Due");
            if (due > now) continue;
            ServerLevel home = recoveryHome(server, record);
            if (home == null) continue;
            if (due == 0) {
                record.putLong("Due", now + delay(record, null));
                data.setDirty();
            } else {
                spawnSnapshot(server, record, home, null);
            }
        }
    }

    private static boolean loaded(ServerLevel level,BlockPos pos){return level.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4)!=null&&level.areEntitiesLoaded(new net.minecraft.world.level.ChunkPos(pos).toLong());}
    private static boolean canRestoreRecord(CompoundTag record){
        if(record.getBoolean("Custom"))return false;
        String profileId=record.getString("Profile");
        if(!profileId.isEmpty())return NpcDefinitions.get(profileId)!=null;
        return record.getBoolean("Resident")&&!record.getCompound("Snapshot").getString("id").isEmpty();
    }
    private static ServerLevel dimension(MinecraftServer server, String name) {
        if (name.isEmpty()) return null;
        var id = ResourceLocation.tryParse(name);
        return id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }

    // Both scheduled recovery and a direct return must wait for the same chunks.
    // Callers first rule out a live actor. A missing, unconfirmed actor may just be unloaded.
    private static ServerLevel recoveryHome(MinecraftServer server, CompoundTag record) {
        if (!canRestoreRecord(record) || record.getBoolean("Moving") || record.hasUUID("AbsorbedBy")) return null;
        var home = dimension(server, record.getString("Dimension"));
        var pos = BlockPos.containing(record.getDouble("HomeX"), record.getDouble("HomeY"), record.getDouble("HomeZ"));
        if (home == null || !loaded(home, pos)
                || InvoluntaryTransfurNegotiation.holdsStoryNpcKey(server, record.getString("Key"))) return null;
        if (!record.getBoolean("ConfirmedGone")) {
            var last = dimension(server, record.getString("LastDimension"));
            if (last == null || !loaded(last, BlockPos.of(record.getLong("LastPos")))) return null;
        }
        return home;
    }

    public static boolean restore(MinecraftServer server, CompoundTag record) {
        long due = record.getLong("Due");
        if (due == 0 || due > server.overworld().getGameTime() || actor(server, record) != null) return false;
        var home = recoveryHome(server, record);
        return home != null && spawnSnapshot(server, record, home, null);
    }

    // The escort can unload before its leader finishes a long teleport. A successful
    // rejoin advances Generation, so the chunk's saved copy can never re-register.
    static void rejoinEscort(MinecraftServer server, CompoundTag record, net.minecraft.server.level.ServerPlayer host) {
        if (!record.getBoolean("Moving") || record.hasUUID("AbsorbedBy") || actor(server, record) != null
                || !canRestoreRecord(record) || InvoluntaryTransfurNegotiation.holdsStoryNpcKey(server, record.getString("Key"))) return;
        spawnSnapshot(server, record, host.serverLevel(), host);
    }

    private static boolean spawnSnapshot(MinecraftServer server, CompoundTag record, ServerLevel level,
                                         net.minecraft.server.level.ServerPlayer escort) {
        var tag=record.getCompound("Snapshot").copy();
        for(String field:List.of("UUID","Passengers","Leash","Brain","ActiveEffects","SleepingX","SleepingY","SleepingZ","Health","Fire","FallDistance","Air","Motion","PortalCooldown","HurtByTimestamp","TicksFrozen"))tag.remove(field);
        tag.putShort("DeathTime",(short)0);tag.putShort("HurtTime",(short)0);tag.putBoolean("NoAI",false);tag.putBoolean("NoGravity",false);
        var id=UUID.randomUUID();tag.putUUID("UUID",id);int generation=record.getInt("Generation")+1;
        tag.getCompound("ForgeData").remove("ChangedSynergyNaturalCampBed");
        clearReturnMarkers(tag.getCompound("ForgeData"));
        tag.getCompound("ForgeData").getCompound(DATA).putInt("Generation",generation);
        var entity=EntityType.loadEntityRecursive(tag,level,e->e);if(!(entity instanceof ChangedEntity mob))return false;
        mob.setHealth(mob.getMaxHealth());mob.setTarget(null);mob.setLastHurtByMob(null);mob.stopSleeping();
        mob.clearFire();mob.fallDistance=0;mob.setAirSupply(mob.getMaxAirSupply());mob.setDeltaMovement(Vec3.ZERO);mob.setPortalCooldown(0);
        var spot = escort == null ? findSpawn(level, record, mob)
                : BondedTeleportSafety.findSafeLanding(level, mob, escort).orElse(null);
        if(spot!=null) {
            mob.setPos(spot.x,spot.y,spot.z);
            var previous=record.copy();record.putInt("Generation",generation);record.putUUID("Actor",id);
            if(level.addFreshEntity(mob)){
                if(previous.hasUUID("Actor")){
                    var aliases=CreatureMorphAliasData.get(server);aliases.record(previous.getUUID("Actor"),id);
                    for(var player:server.getPlayerList().getPlayers())aliases.apply(player);
                }
                record.putLong("Due",0);record.putBoolean("ConfirmedGone",false);StoryNpcData.get(server).setDirty();return true;
            }
            for(String field:new ArrayList<>(record.getAllKeys()))record.remove(field);record.merge(previous);return false;
        }
        mob.discard();return false;
    }
    private static Vec3 findSpawn(ServerLevel level,CompoundTag record,ChangedEntity mob) {
        double hx=record.getDouble("HomeX"),hy=record.getDouble("HomeY"),hz=record.getDouble("HomeZ");
        if(canSpawnAt(level,record,mob,hx,hy,hz))return new Vec3(hx,hy,hz);
        Vec3 best=null;double bestDist=Double.MAX_VALUE;
        int baseY=(int)Math.floor(hy-.01);
        for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++) {
            double x=hx+dx,z=hz+dz;
            if(x<record.getDouble("MinX")||x>=record.getDouble("MaxX")||z<record.getDouble("MinZ")||z>=record.getDouble("MaxZ"))continue;
            for(int dy:new int[]{0,1,-1,2,-2}) {
                double yExact=hy+dy;
                if(canSpawnAt(level,record,mob,x,yExact,z)) {
                    double d=(x-hx)*(x-hx)+(yExact-hy)*(yExact-hy)+(z-hz)*(z-hz);
                    if(d<bestDist){bestDist=d;best=new Vec3(x,yExact,z);}
                }
                var floorPos=BlockPos.containing(x,baseY+dy,z);
                if(!loaded(level,floorPos))continue;
                var shape=level.getBlockState(floorPos).getCollisionShape(level,floorPos);
                if(shape.isEmpty())continue;
                double top=shape.max(Direction.Axis.Y);
                if(!Double.isFinite(top)||top<=0)continue;
                double yTop=floorPos.getY()+top;
                if(Math.abs(yTop-yExact)<1e-4)continue;
                if(canSpawnAt(level,record,mob,x,yTop,z)) {
                    double d=(x-hx)*(x-hx)+(yTop-hy)*(yTop-hy)+(z-hz)*(z-hz);
                    if(d<bestDist){bestDist=d;best=new Vec3(x,yTop,z);}
                }
            }
        }
        return best;
    }
    private static boolean canSpawnAt(ServerLevel level,CompoundTag record,ChangedEntity mob,double x,double y,double z) {
        if(x<record.getDouble("MinX")||x>=record.getDouble("MaxX")||z<record.getDouble("MinZ")||z>=record.getDouble("MaxZ")
                ||y<record.getDouble("MinY")||y+mob.getBbHeight()>record.getDouble("MaxY"))return false;
        var floor=BlockPos.containing(x,y-.05,z);
        if(!loaded(level,floor))return false;
        var state=level.getBlockState(floor);
        if(state.getCollisionShape(level,floor).isEmpty()||BondedTeleportSafety.isDangerous(state))return false;
        boolean supported=state.getCollisionShape(level,floor).toAabbs().stream().map(b->b.move(floor)).anyMatch(b->
                b.maxY>=y-.06&&b.maxY<=y+.02&&b.minX<=x+.001&&b.maxX>=x-.001&&b.minZ<=z+.001&&b.maxZ>=z-.001);
        if(!supported)return false;
        mob.setPos(x,y,z);
        var box=mob.getBoundingBox();
        if(!level.hasChunksAt(BlockPos.containing(box.minX,y,box.minZ),BlockPos.containing(box.maxX,y+mob.getBbHeight(),box.maxZ)))return false;
        return level.noCollision(mob)&&BlockPos.betweenClosedStream(box).noneMatch(p->!level.getFluidState(p).isEmpty()||BondedTeleportSafety.isDangerous(level.getBlockState(p)));
    }
    public static void installConversationGoal(ChangedEntity mob){if(mob.goalSelector.getAvailableGoals().stream().noneMatch(g->g.getGoal() instanceof ConversationGoal))mob.goalSelector.addGoal(-8,new ConversationGoal(mob));}
    private static final class ConversationGoal extends Goal {
        private final ChangedEntity mob;
        ConversationGoal(ChangedEntity mob){this.mob=mob;setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
        @Override public boolean canUse(){return mob.getTarget()==null&&!mob.isSleeping()&&NpcConversations.holds(mob);}
        @Override public void start(){
            mob.getNavigation().stop();
            mob.getMoveControl().setWantedPosition(mob.getX(), mob.getY(), mob.getZ(), 0.0);
            mob.setDeltaMovement(0.0, mob.getDeltaMovement().y, 0.0);
            CreaturePeerInteractionService.cancel(mob);
        }
        @Override public void tick(){
            mob.getNavigation().stop();
            mob.getMoveControl().setWantedPosition(mob.getX(), mob.getY(), mob.getZ(), 0.0);
            mob.setDeltaMovement(0.0, mob.getDeltaMovement().y, 0.0);
            var player=NpcConversations.listener(mob);
            if(player!=null)mob.getLookControl().setLookAt(player,30,30);
        }
    }
}
