package net.parkabird.changedsynergy.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.List;
import java.util.Set;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;
import net.parkabird.changedsynergy.npc.DatapackStoryDiagnostics;
import net.parkabird.changedsynergy.npc.NpcDefinitions;
import net.parkabird.changedsynergy.npc.StoryClueDefinitions;
import net.parkabird.changedsynergy.npc.StoryClueService;
import net.parkabird.changedsynergy.npc.StoryNpcService;
import net.parkabird.changedsynergy.npc.StoryQuestDefinitions;
import net.parkabird.changedsynergy.npc.StoryQuestService;

/** Operator tools for inspecting datapack story NPCs/quests/clues and managing flags/entities. */
public final class StoryDatapackCommand {
    private static final SuggestionProvider<CommandSourceStack> PROFILE_SUGGESTIONS =
            (ctx, builder) -> SharedSuggestionProvider.suggest(NpcDefinitions.ids(), builder);
    private static final SuggestionProvider<CommandSourceStack> QUEST_SUGGESTIONS =
            (ctx, builder) -> SharedSuggestionProvider.suggest(StoryQuestDefinitions.ids(), builder);

    private StoryDatapackCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> create() {
        return Commands.literal("story")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("list")
                        .executes(ctx -> listAll(ctx.getSource()))
                        .then(Commands.literal("npcs").executes(ctx -> listNpcs(ctx.getSource())))
                        .then(Commands.literal("quests").executes(ctx -> listQuests(ctx.getSource())))
                        .then(Commands.literal("clues").executes(ctx -> listClues(ctx.getSource()))))
                .then(Commands.literal("errors")
                        .executes(ctx -> showErrors(ctx.getSource())))
                .then(Commands.literal("spawn")
                        .then(Commands.argument("profile", ResourceLocationArgument.id())
                                .suggests(PROFILE_SUGGESTIONS)
                                .executes(ctx -> spawnNpc(
                                        ctx.getSource(),
                                        ResourceLocationArgument.getId(ctx, "profile").toString(),
                                        ctx.getSource().getPosition()))
                                .then(Commands.argument("pos", Vec3Argument.vec3())
                                        .executes(ctx -> spawnNpc(
                                                ctx.getSource(),
                                                ResourceLocationArgument.getId(ctx, "profile").toString(),
                                                Vec3Argument.getVec3(ctx, "pos"))))))
                .then(Commands.literal("bind")
                        .then(Commands.argument("target", EntityArgument.entity())
                                .then(Commands.argument("profile", ResourceLocationArgument.id())
                                        .suggests(PROFILE_SUGGESTIONS)
                                        .executes(ctx -> bindNpc(
                                                ctx.getSource(),
                                                EntityArgument.getEntity(ctx, "target"),
                                                ResourceLocationArgument.getId(ctx, "profile").toString())))))
                .then(Commands.literal("unbind")
                        .then(Commands.argument("target", EntityArgument.entity())
                                .executes(ctx -> unbindNpc(
                                        ctx.getSource(),
                                        EntityArgument.getEntity(ctx, "target")))))
                .then(Commands.literal("flag")
                        .then(Commands.literal("list")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> listFlags(
                                                ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "player")))))
                        .then(Commands.literal("grant")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("flag", StringArgumentType.string())
                                                .executes(ctx -> grantFlag(
                                                        ctx.getSource(),
                                                        EntityArgument.getPlayer(ctx, "player"),
                                                        StringArgumentType.getString(ctx, "flag"))))))
                        .then(Commands.literal("revoke")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("flag", StringArgumentType.string())
                                                .executes(ctx -> revokeFlag(
                                                        ctx.getSource(),
                                                        EntityArgument.getPlayer(ctx, "player"),
                                                        StringArgumentType.getString(ctx, "flag")))))))
                .then(Commands.literal("quest")
                        .then(Commands.literal("list")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> listPlayerQuests(
                                                ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "player")))))
                        .then(Commands.literal("start")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("quest", ResourceLocationArgument.id())
                                                .suggests(QUEST_SUGGESTIONS)
                                                .executes(ctx -> startQuest(
                                                        ctx.getSource(),
                                                        EntityArgument.getPlayer(ctx, "player"),
                                                        ResourceLocationArgument.getId(ctx, "quest").toString())))))
                        .then(Commands.literal("complete")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("quest", ResourceLocationArgument.id())
                                                .suggests(QUEST_SUGGESTIONS)
                                                .executes(ctx -> completeQuest(
                                                        ctx.getSource(),
                                                        EntityArgument.getPlayer(ctx, "player"),
                                                        ResourceLocationArgument.getId(ctx, "quest").toString())))))
                        .then(Commands.literal("reset")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("quest", ResourceLocationArgument.id())
                                                .suggests(QUEST_SUGGESTIONS)
                                                .executes(ctx -> resetQuest(
                                                        ctx.getSource(),
                                                        EntityArgument.getPlayer(ctx, "player"),
                                                        ResourceLocationArgument.getId(ctx, "quest").toString()))))));
    }

    private static int listAll(CommandSourceStack source) {
        int npcs = NpcDefinitions.all().size();
        int quests = StoryQuestDefinitions.all().size();
        int clues = StoryClueDefinitions.all().size();
        int issues = DatapackStoryDiagnostics.all().size();
        source.sendSuccess(() -> Component.literal(String.format(
                "Story Datapack loaded: %d NPCs, %d quests, %d clues (%d diagnostics).",
                npcs, quests, clues, issues)), false);
        return 1;
    }

    private static int listNpcs(CommandSourceStack source) {
        List<String> ids = NpcDefinitions.ids().stream().sorted().toList();
        source.sendSuccess(() -> Component.literal("Story NPCs (" + ids.size() + "): "
                + (ids.isEmpty() ? "(none)" : String.join(", ", ids))), false);
        return ids.size();
    }

    private static int listQuests(CommandSourceStack source) {
        List<String> ids = StoryQuestDefinitions.ids().stream().sorted().toList();
        source.sendSuccess(() -> Component.literal("Story Quests (" + ids.size() + "): "
                + (ids.isEmpty() ? "(none)" : String.join(", ", ids))), false);
        return ids.size();
    }

    private static int listClues(CommandSourceStack source) {
        List<String> ids = StoryClueDefinitions.all().stream()
                .map(StoryClueDefinitions.ClueDef::id).sorted().toList();
        source.sendSuccess(() -> Component.literal("Story Clues (" + ids.size() + "): "
                + (ids.isEmpty() ? "(none)" : String.join(", ", ids))), false);
        return ids.size();
    }

    private static int showErrors(CommandSourceStack source) {
        List<DatapackStoryDiagnostics.Entry> entries = DatapackStoryDiagnostics.all();
        if (entries.isEmpty()) {
            source.sendSuccess(() -> Component.literal("Story Datapack diagnostics: no warnings or errors.")
                    .withStyle(ChatFormatting.GREEN), false);
            return 1;
        }
        source.sendSuccess(() -> Component.literal("Story Datapack diagnostics (" + entries.size() + "):"), false);
        for (DatapackStoryDiagnostics.Entry e : entries) {
            ChatFormatting color = e.severity() == DatapackStoryDiagnostics.Severity.ERROR
                    ? ChatFormatting.RED
                    : ChatFormatting.YELLOW;
            source.sendSuccess(() -> Component.literal("[" + e.severity() + "][" + e.category() + "] "
                    + e.source() + ": " + e.message()).withStyle(color), false);
        }
        return entries.size();
    }

    private static int spawnNpc(CommandSourceStack source, String profileId, Vec3 pos) {
        NpcDefinitions.Profile profile = NpcDefinitions.get(profileId);
        if (profile == null) {
            source.sendFailure(Component.literal("Unknown Story NPC profile: " + profileId));
            return 0;
        }
        if (profile.species().isEmpty()) {
            source.sendFailure(Component.literal("Profile '" + profileId + "' does not define 'species'. Use '/changedsynergy story bind' instead."));
            return 0;
        }
        ResourceLocation typeId = ResourceLocation.tryParse(profile.species());
        if (typeId == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(typeId)) {
            source.sendFailure(Component.literal("Unknown species entity type: " + profile.species()));
            return 0;
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(typeId);
        ServerLevel level = source.getLevel();
        Entity created = type.create(level);
        if (!(created instanceof ChangedEntity mob)) {
            if (created != null) {
                created.discard();
            }
            source.sendFailure(Component.literal("Entity type '" + profile.species() + "' is not a ChangedEntity."));
            return 0;
        }
        mob.moveTo(pos.x, pos.y, pos.z, source.getRotation().y, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.COMMAND, null, null);
        StoryNpcService.applyProfileToEntity(mob, profile);
        if (!level.addFreshEntity(mob)) {
            mob.discard();
            source.sendFailure(Component.literal("Failed to add Story NPC entity to level."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Spawned Story NPC '" + profileId + "' as " + profile.species()), true);
        return 1;
    }

    private static int bindNpc(CommandSourceStack source, Entity target, String profileId) {
        if (!(target instanceof ChangedEntity mob)) {
            source.sendFailure(Component.literal("Target must be a ChangedEntity."));
            return 0;
        }
        NpcDefinitions.Profile profile = NpcDefinitions.get(profileId);
        if (profile == null) {
            source.sendFailure(Component.literal("Unknown Story NPC profile: " + profileId));
            return 0;
        }
        StoryNpcService.applyProfileToEntity(mob, profile);
        source.sendSuccess(() -> Component.literal("Bound " + mob.getDisplayName().getString()
                + " to Story NPC profile '" + profileId + "'"), true);
        return 1;
    }

    private static int unbindNpc(CommandSourceStack source, Entity target) {
        if (!(target instanceof ChangedEntity mob)) {
            source.sendFailure(Component.literal("Target must be a ChangedEntity."));
            return 0;
        }
        if (!StoryNpcService.clearCustomProfile(mob)) {
            source.sendFailure(Component.literal("Target has no Story NPC profile binding."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Unbound Story NPC profile from " + mob.getDisplayName().getString()), true);
        return 1;
    }

    private static int listFlags(CommandSourceStack source, ServerPlayer player) {
        Set<String> flags = StoryClueService.flags(player);
        List<String> sorted = flags.stream().sorted().toList();
        source.sendSuccess(() -> Component.literal(player.getGameProfile().getName() + " flags (" + sorted.size() + "): "
                + (sorted.isEmpty() ? "(none)" : String.join(", ", sorted))), false);
        return sorted.size();
    }

    private static int grantFlag(CommandSourceStack source, ServerPlayer player, String flag) {
        if (flag == null || flag.isBlank()) {
            source.sendFailure(Component.literal("Flag cannot be blank."));
            return 0;
        }
        boolean added = StoryClueService.unlock(player, flag);
        source.sendSuccess(() -> Component.literal((added ? "Granted" : "Already had")
                + " flag '" + flag + "' for " + player.getGameProfile().getName()), true);
        return 1;
    }

    private static int revokeFlag(CommandSourceStack source, ServerPlayer player, String flag) {
        boolean removed = StoryClueService.revoke(player, flag);
        if (!removed) {
            source.sendFailure(Component.literal(player.getGameProfile().getName() + " does not have flag '" + flag + "'"));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Revoked flag '" + flag + "' from " + player.getGameProfile().getName()), true);
        return 1;
    }

    private static int listPlayerQuests(CommandSourceStack source, ServerPlayer player) {
        List<String> active = StoryQuestService.activeQuests(player).stream().sorted().toList();
        List<String> completed = StoryQuestService.completedQuests(player).stream().sorted().toList();
        source.sendSuccess(() -> Component.literal(player.getGameProfile().getName()
                + " quests — Active (" + active.size() + "): " + (active.isEmpty() ? "(none)" : String.join(", ", active))
                + " | Completed (" + completed.size() + "): " + (completed.isEmpty() ? "(none)" : String.join(", ", completed))), false);
        return 1;
    }

    private static int startQuest(CommandSourceStack source, ServerPlayer player, String questId) {
        if (StoryQuestDefinitions.get(questId) == null) {
            source.sendFailure(Component.literal("Unknown quest id: " + questId));
            return 0;
        }
        if (!StoryQuestService.startQuest(player, questId)) {
            source.sendFailure(Component.literal("Quest '" + questId + "' is not currently available for " + player.getGameProfile().getName()));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Started quest '" + questId + "' for " + player.getGameProfile().getName()), true);
        return 1;
    }

    private static int completeQuest(CommandSourceStack source, ServerPlayer player, String questId) {
        if (StoryQuestDefinitions.get(questId) == null) {
            source.sendFailure(Component.literal("Unknown quest id: " + questId));
            return 0;
        }
        if (!StoryQuestService.completeQuest(player, null, questId)) {
            source.sendFailure(Component.literal("Quest '" + questId + "' is not ready or active for " + player.getGameProfile().getName()));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Completed quest '" + questId + "' for " + player.getGameProfile().getName()), true);
        return 1;
    }

    private static int resetQuest(CommandSourceStack source, ServerPlayer player, String questId) {
        if (!StoryQuestService.resetQuest(player, questId)) {
            source.sendFailure(Component.literal(player.getGameProfile().getName() + " had no progress on quest '" + questId + "'"));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Reset quest '" + questId + "' for " + player.getGameProfile().getName()), true);
        return 1;
    }
}
