package net.parkabird.changedsynergy.npc;

import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** World-owned identities, clues/flags, and quest states outlive replaceable physical entities. */
public final class StoryNpcData extends SavedData {
    public record PlayerQuestState(Set<String> active, Set<String> completed) {
    }

    public final Map<String, CompoundTag> records = new LinkedHashMap<>();
    // Derived from Records. Never scan every camp resident to tick a handful of travelling NPCs.
    final Set<String> relocations = new LinkedHashSet<>();
    Set<UUID> notifiedVisitors = Set.of();
    public final Map<UUID, Set<String>> clues = new HashMap<>();
    public final Map<UUID, PlayerQuestState> quests = new HashMap<>();
    public final CompoundTag sharedProfiles = new CompoundTag();

    public static StoryNpcData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                StoryNpcData::load, StoryNpcData::new, "changed_synergy_story_npcs");
    }

    public CompoundTag sharedProfile(String profileId) {
        if (!sharedProfiles.contains(profileId, Tag.TAG_COMPOUND)) {
            sharedProfiles.put(profileId, new CompoundTag());
        }
        return sharedProfiles.getCompound(profileId);
    }

    public PlayerQuestState questState(UUID playerId) {
        return quests.computeIfAbsent(playerId, id -> new PlayerQuestState(new LinkedHashSet<>(), new LinkedHashSet<>()));
    }

    // Only a template record without an actor or generation can adopt any legacy generation.
    static boolean matchesActor(CompoundTag record, int generation, UUID id) {
        if (record.hasUUID("Actor") && !record.getUUID("Actor").equals(id)) return false;
        return !record.hasUUID("Actor") && !record.contains("Generation") || record.getInt("Generation") == generation;
    }

    public static StoryNpcData load(CompoundTag root) {
        var data = new StoryNpcData();
        for (var t : root.getList("Records", Tag.TAG_COMPOUND)) {
            var r = (CompoundTag) t;
            var record = r.copy();
            AreaZeroSubject.upgradeRecord(record);
            String key = record.getString("Key");
            if (key.equals(r.getString("Key"))) {
                data.records.put(key, record);
            } else {
                // A partially migrated save can contain both keys. Keep the newer story progress.
                data.records.putIfAbsent(key, record);
                data.setDirty();
            }
        }
        data.records.forEach((key, record) -> {
            if (record.hasUUID("Host")) data.relocations.add(key);
        });
        for (var t : root.getList("Clues", Tag.TAG_COMPOUND)) {
            var entry = (CompoundTag) t;
            if (!entry.hasUUID("Player")) {
                continue;
            }
            var set = new HashSet<String>();
            for (var s : entry.getList("Unlocked", Tag.TAG_STRING)) {
                set.add(s.getAsString());
            }
            data.clues.put(entry.getUUID("Player"), set);
        }
        for (var t : root.getList("Quests", Tag.TAG_COMPOUND)) {
            var entry = (CompoundTag) t;
            if (!entry.hasUUID("Player")) {
                continue;
            }
            Set<String> active = new LinkedHashSet<>();
            for (var s : entry.getList("Active", Tag.TAG_STRING)) {
                active.add(s.getAsString());
            }
            Set<String> completed = new LinkedHashSet<>();
            for (var s : entry.getList("Completed", Tag.TAG_STRING)) {
                completed.add(s.getAsString());
            }
            if (!active.isEmpty() || !completed.isEmpty()) {
                data.quests.put(entry.getUUID("Player"), new PlayerQuestState(active, completed));
            }
        }
        if (root.contains("SharedProfiles", Tag.TAG_COMPOUND)) {
            data.sharedProfiles.merge(root.getCompound("SharedProfiles").copy());
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag root) {
        var list = new ListTag();
        records.values().forEach(r -> list.add(r.copy()));
        root.put("Records", list);

        var clueList = new ListTag();
        for (var e : clues.entrySet()) {
            if (e.getValue().isEmpty()) {
                continue;
            }
            var tag = new CompoundTag();
            tag.putUUID("Player", e.getKey());
            var unlocked = new ListTag();
            e.getValue().forEach(c -> unlocked.add(StringTag.valueOf(c)));
            tag.put("Unlocked", unlocked);
            clueList.add(tag);
        }
        root.put("Clues", clueList);

        var questList = new ListTag();
        for (var e : quests.entrySet()) {
            PlayerQuestState qs = e.getValue();
            if (qs.active().isEmpty() && qs.completed().isEmpty()) {
                continue;
            }
            var tag = new CompoundTag();
            tag.putUUID("Player", e.getKey());
            var active = new ListTag();
            qs.active().forEach(q -> active.add(StringTag.valueOf(q)));
            var completed = new ListTag();
            qs.completed().forEach(q -> completed.add(StringTag.valueOf(q)));
            tag.put("Active", active);
            tag.put("Completed", completed);
            questList.add(tag);
        }
        if (!questList.isEmpty()) {
            root.put("Quests", questList);
        }

        if (!sharedProfiles.isEmpty()) {
            root.put("SharedProfiles", sharedProfiles.copy());
        }
        return root;
    }
}
