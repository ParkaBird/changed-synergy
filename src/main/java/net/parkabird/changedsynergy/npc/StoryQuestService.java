package net.parkabird.changedsynergy.npc;

import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.parkabird.changedsynergy.ai.CreaturePersonality;

/**
 * Server-authoritative lifecycle, objective verification, atomic item transactions,
 * rewards, and NPC dialogue integration for datapack-defined {@link StoryQuestDefinitions}.
 */
public final class StoryQuestService {
    private StoryQuestService() {
    }

    public static Set<String> activeQuests(ServerPlayer player) {
        if (player == null || player.server == null) {
            return Set.of();
        }
        return Set.copyOf(StoryNpcData.get(player.server).questState(player.getUUID()).active());
    }

    public static Set<String> completedQuests(ServerPlayer player) {
        if (player == null || player.server == null) {
            return Set.of();
        }
        return Set.copyOf(StoryNpcData.get(player.server).questState(player.getUUID()).completed());
    }

    public static boolean isActive(ServerPlayer player, String questId) {
        if (player == null || player.server == null || questId == null || questId.isEmpty()) {
            return false;
        }
        return StoryNpcData.get(player.server).questState(player.getUUID()).active().contains(questId);
    }

    public static boolean isCompleted(ServerPlayer player, String questId) {
        if (player == null || player.server == null || questId == null || questId.isEmpty()) {
            return false;
        }
        return StoryNpcData.get(player.server).questState(player.getUUID()).completed().contains(questId);
    }

    public static boolean isAvailable(ServerPlayer player, String questId) {
        StoryQuestDefinitions.Quest quest = StoryQuestDefinitions.get(questId);
        if (quest == null || player == null || player.server == null) {
            return false;
        }
        if (isActive(player, questId)) {
            return false;
        }
        if (!quest.repeatable() && isCompleted(player, questId)) {
            return false;
        }
        for (String reqFlag : quest.requiresFlags()) {
            if (!StoryClueService.hasFlag(player, reqFlag)) {
                return false;
            }
        }
        for (String reqQuest : quest.requiresQuests()) {
            if (!isCompleted(player, reqQuest)) {
                return false;
            }
        }
        return true;
    }

    public static boolean areObjectivesMet(ServerPlayer player, StoryQuestDefinitions.Quest quest) {
        if (player == null || quest == null) {
            return false;
        }
        for (StoryQuestDefinitions.Objective obj : quest.objectives()) {
            if (!isObjectiveMet(player, obj)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isObjectiveMet(ServerPlayer player, StoryQuestDefinitions.Objective obj) {
        return switch (obj.type()) {
            case "collect_item" -> countItem(player, obj.target()) >= obj.count();
            case "has_flag", "has_clue" -> StoryClueService.hasFlag(player, obj.target());
            case "talk_to_npc" -> hasSeenNpcNode(player, obj.target(), obj.node());
            case "advancement" -> hasAdvancement(player, obj.target());
            case "dimension" -> player.level().dimension().location().toString().equals(obj.target());
            default -> false;
        };
    }

    public static boolean isReadyToComplete(ServerPlayer player, String questId) {
        StoryQuestDefinitions.Quest quest = StoryQuestDefinitions.get(questId);
        return quest != null && isActive(player, questId) && areObjectivesMet(player, quest);
    }

    public static boolean startQuest(ServerPlayer player, String questId) {
        StoryQuestDefinitions.Quest quest = StoryQuestDefinitions.get(questId);
        if (quest == null || !isAvailable(player, questId)) {
            return false;
        }
        var data = StoryNpcData.get(player.server);
        if (data.questState(player.getUUID()).active().add(questId)) {
            data.setDirty();
            player.displayClientMessage(Component.translatable(
                    "message.changed_synergy.quest.started",
                    Component.translatable(quest.title())), true);
            return true;
        }
        return false;
    }

    public static boolean completeQuest(ServerPlayer player, @Nullable ChangedEntity npc, String questId) {
        StoryQuestDefinitions.Quest quest = StoryQuestDefinitions.get(questId);
        if (quest == null || !isActive(player, questId) || !areObjectivesMet(player, quest)) {
            return false;
        }
        // Validate & consume collect_item requirements atomically.
        if (quest.consumeItems()) {
            for (StoryQuestDefinitions.Objective obj : quest.objectives()) {
                if ("collect_item".equals(obj.type()) && countItem(player, obj.target()) < obj.count()) {
                    return false;
                }
            }
            for (StoryQuestDefinitions.Objective obj : quest.objectives()) {
                if ("collect_item".equals(obj.type())) {
                    takeItem(player, obj.target(), obj.count());
                }
            }
        }

        var data = StoryNpcData.get(player.server);
        StoryNpcData.PlayerQuestState state = data.questState(player.getUUID());
        state.active().remove(questId);
        state.completed().add(questId);
        data.setDirty();

        StoryQuestDefinitions.Rewards rewards = quest.rewards();
        for (StoryQuestDefinitions.ItemRequirement itemReq : rewards.items()) {
            giveItem(player, itemReq.itemId(), itemReq.count());
        }
        for (String flag : rewards.flags()) {
            StoryClueService.unlock(player, flag);
        }
        if (rewards.familiarity() != 0 && npc != null) {
            CreaturePersonality.establishRelationship(npc, player);
            CreaturePersonality.adjustFamiliarity(npc, player, rewards.familiarity());
        }
        if (rewards.xp() > 0) {
            player.giveExperiencePoints(rewards.xp());
        }
        player.displayClientMessage(Component.translatable(
                "message.changed_synergy.quest.completed",
                Component.translatable(quest.title())), true);
        return true;
    }

    public static boolean resetQuest(ServerPlayer player, String questId) {
        if (player == null || player.server == null || questId == null || questId.isEmpty()) {
            return false;
        }
        var data = StoryNpcData.get(player.server);
        StoryNpcData.PlayerQuestState state = data.questState(player.getUUID());
        boolean changed = state.active().remove(questId) | state.completed().remove(questId);
        if (changed) {
            data.setDirty();
        }
        return changed;
    }

    public static boolean hasSeenNpcNode(ServerPlayer player, String profileId, String node) {
        if (player == null || player.server == null || profileId == null || profileId.isEmpty()) {
            return false;
        }
        StoryNpcData store = StoryNpcData.get(player.server);
        String pid = player.getUUID().toString();
        CompoundTag shared = store.sharedProfile(profileId);
        if (shared.getCompound("Progress").getCompound(pid).getBoolean(node)) {
            return true;
        }
        for (CompoundTag record : store.records.values()) {
            if (profileId.equals(record.getString("Profile"))
                    && record.getCompound("Progress").getCompound(pid).getBoolean(node)) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasAdvancement(ServerPlayer player, String advancementId) {
        if (player == null || player.server == null || advancementId == null) {
            return false;
        }
        ResourceLocation id = ResourceLocation.tryParse(advancementId);
        if (id == null) {
            return false;
        }
        var adv = player.server.getAdvancements().getAdvancement(id);
        return adv != null && player.getAdvancements().getOrStartProgress(adv).isDone();
    }

    public static int countItem(ServerPlayer player, String itemId) {
        Item item = resolveItem(itemId);
        if (item == null || player == null) {
            return 0;
        }
        int total = 0;
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    public static boolean takeItem(ServerPlayer player, String itemId, int count) {
        if (count <= 0) {
            return true;
        }
        Item item = resolveItem(itemId);
        if (item == null || player == null || countItem(player, itemId) < count) {
            return false;
        }
        int remaining = count;
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty() || !stack.is(item)) {
                continue;
            }
            int take = Math.min(remaining, stack.getCount());
            stack.shrink(take);
            if (stack.isEmpty()) {
                inv.setItem(i, ItemStack.EMPTY);
            }
            remaining -= take;
        }
        inv.setChanged();
        return remaining == 0;
    }

    public static boolean giveItem(ServerPlayer player, String itemId, int count) {
        if (count <= 0) {
            return true;
        }
        Item item = resolveItem(itemId);
        if (item == null || player == null) {
            return false;
        }
        int remaining = count;
        while (remaining > 0) {
            int batch = Math.min(remaining, item.getMaxStackSize());
            ItemStack stack = new ItemStack(item, batch);
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
            remaining -= batch;
        }
        player.getInventory().setChanged();
        return true;
    }

    @Nullable
    private static Item resolveItem(String itemId) {
        ResourceLocation id = ResourceLocation.tryParse(itemId);
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
            return null;
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        return item == Items.AIR ? null : item;
    }

    // ---- Dynamic Quest Dialogue Injection ----

    public static void injectQuestChoices(
            ChangedEntity npc,
            ServerPlayer player,
            NpcDefinitions.Profile profile,
            List<NpcDefinitions.Choice> choices) {
        if (profile == null || profile.quests().isEmpty() || player == null) {
            return;
        }
        for (String questId : profile.quests()) {
            StoryQuestDefinitions.Quest quest = StoryQuestDefinitions.get(questId);
            if (quest == null) {
                continue;
            }
            if (isReadyToComplete(player, questId)) {
                choices.add(0, new NpcDefinitions.Choice(
                        "quest_open_complete:" + questId,
                        "npc.changed_synergy.quest.choice.complete",
                        "quest_ready:" + questId,
                        "always",
                        "none",
                        List.of()));
            } else if (isActive(player, questId)) {
                choices.add(0, new NpcDefinitions.Choice(
                        "quest_open_progress:" + questId,
                        "npc.changed_synergy.quest.choice.progress",
                        "quest_progress:" + questId,
                        "always",
                        "none",
                        List.of()));
            } else if (isAvailable(player, questId)) {
                choices.add(0, new NpcDefinitions.Choice(
                        "quest_open_offer:" + questId,
                        "npc.changed_synergy.quest.choice.offer",
                        "quest_offer:" + questId,
                        "always",
                        "none",
                        List.of()));
            }
        }
    }

    public static NpcDefinitions.Node buildVirtualNode(
            ChangedEntity npc,
            ServerPlayer player,
            String virtualNodeId) {
        int colon = virtualNodeId.indexOf(':');
        if (colon <= 0 || colon >= virtualNodeId.length() - 1) {
            return fallbackNode();
        }
        String kind = virtualNodeId.substring(0, colon);
        String questId = virtualNodeId.substring(colon + 1);
        StoryQuestDefinitions.Quest quest = StoryQuestDefinitions.get(questId);
        if (quest == null) {
            return fallbackNode();
        }
        StoryQuestDefinitions.QuestDialogue dlg = quest.dialogue();
        return switch (kind) {
            case "quest_offer" -> {
                String text = !dlg.offer().isEmpty()
                        ? dlg.offer()
                        : (!quest.description().isEmpty() ? quest.description() : "npc.changed_synergy.quest.default.offer");
                String acceptText = !dlg.acceptChoice().isEmpty()
                        ? dlg.acceptChoice()
                        : "npc.changed_synergy.quest.default.accept";
                yield new NpcDefinitions.Node(
                        List.of(spoken(text, "curious")),
                        List.of(
                                new NpcDefinitions.Choice(
                                        "quest_accept:" + questId,
                                        acceptText,
                                        "quest_accepted:" + questId,
                                        "always",
                                        "start_quest:" + questId,
                                        List.of()),
                                backChoice()));
            }
            case "quest_accepted" -> {
                String text = !dlg.accepted().isEmpty()
                        ? dlg.accepted()
                        : "npc.changed_synergy.quest.default.accepted";
                yield new NpcDefinitions.Node(
                        List.of(spoken(text, "happy")),
                        List.of(backChoice(), closeChoice()));
            }
            case "quest_progress" -> {
                String text = !dlg.inProgress().isEmpty()
                        ? dlg.inProgress()
                        : "npc.changed_synergy.quest.default.in_progress";
                yield new NpcDefinitions.Node(
                        List.of(spoken(text, "neutral")),
                        List.of(backChoice(), closeChoice()));
            }
            case "quest_ready" -> {
                String text = !dlg.completeChoice().isEmpty()
                        ? dlg.completeChoice()
                        : "npc.changed_synergy.quest.default.complete";
                String completeChoiceText = !dlg.completeChoice().isEmpty()
                        ? dlg.completeChoice()
                        : "npc.changed_synergy.quest.default.complete";
                yield new NpcDefinitions.Node(
                        List.of(spoken(text, "happy")),
                        List.of(
                                new NpcDefinitions.Choice(
                                        "quest_finish:" + questId,
                                        completeChoiceText,
                                        "quest_completed:" + questId,
                                        "always",
                                        "complete_quest:" + questId,
                                        List.of()),
                                backChoice()));
            }
            case "quest_completed" -> {
                String text = !dlg.completed().isEmpty()
                        ? dlg.completed()
                        : "npc.changed_synergy.quest.default.completed";
                yield new NpcDefinitions.Node(
                        List.of(spoken(text, "happy")),
                        List.of(backChoice(), closeChoice()));
            }
            default -> fallbackNode();
        };
    }

    public static ListTag questChoiceArguments(String choiceId) {
        ListTag args = new ListTag();
        if (choiceId == null) {
            return args;
        }
        int colon = choiceId.indexOf(':');
        if (colon > 0 && colon < choiceId.length() - 1) {
            String questId = choiceId.substring(colon + 1);
            StoryQuestDefinitions.Quest quest = StoryQuestDefinitions.get(questId);
            if (quest != null) {
                args.add(StringTag.valueOf(Component.Serializer.toJson(Component.translatable(quest.title()))));
            }
        }
        return args;
    }

    private static NpcDefinitions.Line spoken(String text, String emotion) {
        return new NpcDefinitions.Line(
                "spoken",
                "always",
                List.of(new NpcDefinitions.Part(text, "auto", 0, emotion, 1.0F, 1.0F, false)));
    }

    private static NpcDefinitions.Choice backChoice() {
        return new NpcDefinitions.Choice("quest_back", "npc.changed_synergy.quest.default.back", "root", "always", "none", List.of());
    }

    private static NpcDefinitions.Choice closeChoice() {
        return new NpcDefinitions.Choice("quest_close", "npc.changed_synergy.choice.leave", "root", "always", "close", List.of());
    }

    private static NpcDefinitions.Node fallbackNode() {
        return new NpcDefinitions.Node(
                List.of(spoken("npc.changed_synergy.quest.default.in_progress", "neutral")),
                List.of(backChoice(), closeChoice()));
    }
}
