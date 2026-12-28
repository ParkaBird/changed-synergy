package net.parkabird.changedsynergy.npc;

import java.util.*;
import net.ltxprogrammer.changed.block.entity.TextBlockEntity;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.init.ChangedBlocks;
import net.ltxprogrammer.changed.world.inventory.ClipboardMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.parkabird.changedsynergy.ai.*;
import net.parkabird.changedsynergy.compat.TrueTransfurCompat;

/** The structure key stays fixed. Only a successful survey replaces the current home. */
@Mod.EventBusSubscriber(modid = "changed_synergy")
public final class NpcRelocation {
    private static final String HOST = "Host", ORIGINAL = "OriginalHome", MOVING = "Moving";
    private static final String PREFIX = "message.changed_synergy.move.";
    private static final List<String> ADDRESS = List.of("Dimension", "HomeX", "HomeY", "HomeZ",
            "MinX", "MinY", "MinZ", "MaxX", "MaxY", "MaxZ");

    private NpcRelocation() {}

    private static final String FAREWELL = """
            I've moved, my friend~

            I packed the loom last. Then I spotted a loose thread on my travelling coat.

            So I packed it last twice.

            — The Tailor""";

    // Template clipboard (5,2,5) relative to the tailor's original feet (7,1,7).
    static BlockPos clipboardPos(CompoundTag home, int rotation) {
        var feet = BlockPos.containing(home.getDouble("HomeX"), home.getDouble("HomeY"), home.getDouble("HomeZ"));
        return feet.offset(new BlockPos(-2, 1, -2).rotate(Rotation.values()[Math.floorMod(rotation, 4)]));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void readClipboard(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator()
                || event.getUseBlock() == net.minecraftforge.eventbus.api.Event.Result.DENY
                || player.isSecondaryUseActive() && !player.getItemInHand(event.getHand()).isEmpty()) return;
        var pos = event.getPos();
        var level = player.serverLevel();
        var state = level.getBlockState(pos);
        if (!state.is(ChangedBlocks.CLIPBOARD.get()) || !(level.getBlockEntity(pos) instanceof TextBlockEntity board)
                || !board.getText().isEmpty()) return;

        var data = StoryNpcData.get(player.server);
        for (String key : data.relocations) {
            var record = data.records.get(key);
            if (record == null || !record.contains(ORIGINAL)
                    || !StigerTailorService.PROFILE_ID.equals(record.getString("Profile"))) continue;
            var home = record.getCompound(ORIGINAL);
            if (!level.dimension().location().toString().equals(home.getString("Dimension"))) continue;
            var resident = record.getCompound("Snapshot").getCompound("ForgeData").getCompound(StructureResidentGoal.DATA);
            if (!pos.equals(clipboardPos(home, resident.getInt("PlacementRotation")))) continue;

            // Changed only permits writing once. Give the reader a detached page so the
            // original remains intact even if the hut unloads before the tailor returns.
            var page = new TextBlockEntity(pos, state);
            page.setText(FAREWELL);
            NetworkHooks.openScreen(player, new SimpleMenuProvider(
                    (id, inventory, reader) -> new ClipboardMenu(id, inventory, pos, state, page),
                    board.getDisplayName()), buffer -> buffer.writeUtf(FAREWELL));
            event.setCancellationResult(InteractionResult.CONSUME);
            event.setCanceled(true);
            return;
        }
    }

    private static CompoundTag record(ChangedEntity npc) {
        if (!(npc.level() instanceof ServerLevel level) || !StigerTailorService.isStigerTailor(npc)) return null;
        var r = StoryNpcService.currentRecord(StoryNpcData.get(level.getServer()), npc);
        return r == null || r.getBoolean("Custom") || !r.contains("HomeX") ? null : r;
    }

    private static String action(ChangedEntity npc, ServerPlayer player, CompoundTag r) {
        if (r == null || StoryNpcService.pendingTransfer(npc) || r.hasUUID("AbsorbedBy")) return "";
        if (r.hasUUID(HOST)) {
            if (!player.getUUID().equals(r.getUUID(HOST))) return "";
            return r.getBoolean(MOVING) ? "settle" : "again";
        }
        if (CreaturePersonality.familiarity(npc, player) < 40) return "";
        var data = StoryNpcData.get(player.server);
        for (String key : data.relocations) {
            var other = data.records.get(key);
            if (other != null && other.hasUUID(HOST) && other.getUUID(HOST).equals(player.getUUID())
                    && other.getString("Profile").equals(r.getString("Profile"))) return "";
        }
        return "invite";
    }

    public static void populate(ChangedEntity npc, ServerPlayer player, CompoundTag menu) {
        String action = action(npc, player, record(npc));
        if (action.isEmpty()) return;
        menu.putString("MoveAction", action);
        if (action.equals("settle")) {
            var body = TrueTransfurCompat.interactionBody(player);
            BlockPos loom = TailorWorkshop.nearestLoom(player.serverLevel(), body.blockPosition(), 2);
            if (loom != null) menu.putLong("MoveLoom", loom.asLong());
        }
    }

    public static void select(ChangedEntity npc, ServerPlayer player, String command, CompoundTag menu) {
        var r = record(npc);
        String expected = action(npc, player, r);
        if (expected.isEmpty() || !expected.equals(menu.getString("MoveAction")) || !npc.isAlive()
                || npc.isRemoved() || npc.level() != player.level() || !player.isAlive() || player.isSpectator()
                || npc.distanceToSqr(TrueTransfurCompat.interactionBody(player)) > 64) return;
        if (NpcConversations.holds(npc) || npc.isLeashed() || npc.isPassenger() || npc.isVehicle()
                || CreatureGrabService.isGrabberBusy(npc) || npc.isSleeping() || npc.getTarget() != null) {
            player.displayClientMessage(Component.translatable("npc.changed_synergy.busy"), true);
            return;
        }
        var data = StoryNpcData.get(player.server);
        if (command.equals("move_" + expected)) {
            if (expected.equals("settle")) {
                BlockPos loom = menu.contains("MoveLoom") ? BlockPos.of(menu.getLong("MoveLoom")) : null;
                var body = TrueTransfurCompat.interactionBody(player);
                if (loom != null && (!body.blockPosition().closerThan(loom, 8) || !npc.blockPosition().closerThan(loom, 9))) {
                    tell(player, "near");
                    return;
                }
                var survey = TailorWorkshop.inspect(player.serverLevel(), npc, loom);
                if (survey.station() == null) {
                    tell(player, survey.error(), survey.count());
                    return;
                }
                settle(npc, r, loom, survey.station());
                tell(player, "settled");
            } else {
                r.putUUID(HOST, player.getUUID());
                r.putBoolean(MOVING, true);
                data.relocations.add(r.getString("Key"));
                CreaturePeerInteractionService.cancel(npc);
                StructureResidentGoal.changeStation(npc, player.getUUID());
                tell(player, "started");
            }
            StoryNpcService.snapshot(npc, r);
            data.setDirty();
        } else if (command.equals("move_cancel") && expected.equals("settle")) {
            sendHome(player.server, r, npc, false);
            tell(player, "cancelled");
        } else if (command.equals("move_return") && expected.equals("again")) {
            sendHome(player.server, r, npc, true);
            tell(player, "returned");
        }
    }

    private static void tell(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable(PREFIX + key, args), false);
    }

    private static void copyAddress(CompoundTag from, CompoundTag to) {
        for (String field : ADDRESS) if (from.contains(field)) to.put(field, from.get(field).copy());
    }

    private static void settle(ChangedEntity npc, CompoundTag r, BlockPos loom, BlockPos station) {
        if (!r.contains(ORIGINAL)) {
            var origin = new CompoundTag();
            copyAddress(r, origin);
            r.put(ORIGINAL, origin);
        }
        r.remove(MOVING);
        r.putLong("Loom", loom.asLong());
        r.putString("Dimension", npc.level().dimension().location().toString());
        var feet = Vec3.atBottomCenterOf(station);
        r.putDouble("HomeX", feet.x);
        r.putDouble("HomeY", feet.y);
        r.putDouble("HomeZ", feet.z);
        int radius = TailorWorkshop.RADIUS;
        r.putDouble("MinX", loom.getX() - radius);
        r.putDouble("MaxX", loom.getX() + radius + 1);
        r.putDouble("MinZ", loom.getZ() - radius);
        r.putDouble("MaxZ", loom.getZ() + radius + 1);
        r.putDouble("MinY", loom.getY() - 1);
        r.putDouble("MaxY", loom.getY() + 4);
        copyAddress(r, npc.getPersistentData().getCompound(StructureResidentGoal.DATA));
        StructureResidentGoal.changeStation(npc, null);
        NaturalCampService.markWantsStation(npc);
    }

    static boolean canTakeOrder(ChangedEntity npc, ServerPlayer player) {
        var r = record(npc);
        if (r == null || !r.contains(ORIGINAL)) return true;
        var level = player.serverLevel();
        if (level.dimension().location().toString().equals(r.getString("Dimension"))
                && TailorWorkshop.nearestLoom(level, BlockPos.of(r.getLong("Loom")), 0) != null) return true;
        tell(player, "closed");
        return false;
    }

    private static void stopMoving(StoryNpcData data, CompoundTag r) {
        r.remove(MOVING);
        if (!r.contains(ORIGINAL)) {
            r.remove(HOST);
            data.relocations.remove(r.getString("Key"));
        }
        data.setDirty();
    }

    static void died(StoryNpcData data, CompoundTag r, ChangedEntity npc) {
        if (!r.getBoolean(MOVING)) return;
        stopMoving(data, r);
        StructureResidentGoal.clearEscort(npc.getPersistentData());
    }

    // A remote workshop need not be loaded. Retire the old generation immediately and
    // let the normal story recovery path place the actor when the destination loads.
    private static void sendHome(MinecraftServer server, CompoundTag r, ChangedEntity npc, boolean original) {
        var data = StoryNpcData.get(server);
        if (original) {
            copyAddress(r.getCompound(ORIGINAL), r);
            r.remove(ORIGINAL);
            r.remove("Loom");
        }
        stopMoving(data, r);
        if (npc != null) StoryNpcService.snapshot(npc, r);
        var saved = r.getCompound("Snapshot").getCompound("ForgeData");
        StructureResidentGoal.clearEscort(saved);
        copyAddress(r, saved.getCompound(StructureResidentGoal.DATA));
        r.putInt("Generation", r.getInt("Generation") + 1);
        r.putBoolean("ConfirmedGone", true);
        r.putLong("Due", Math.max(1, server.overworld().getGameTime()));
        if (npc != null) npc.discard();
        StoryNpcService.restore(server, r);
    }

    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) interrupt(player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) interrupt(player);
    }

    private static void interrupt(ServerPlayer player) {
        var data = StoryNpcData.get(player.server);
        for (var key : List.copyOf(data.relocations)) {
            var r = data.records.get(key);
            if (r != null && r.getBoolean(MOVING) && player.getUUID().equals(r.getUUID(HOST)))
                sendHome(player.server, r, StoryNpcService.actor(player.server, r), false);
        }
    }

    static void tick(MinecraftServer server, StoryNpcData data) {
        Set<UUID> visitors = new HashSet<>();
        for (var key : List.copyOf(data.relocations)) {
            var r = data.records.get(key);
            if (r == null || !r.hasUUID(HOST)) {
                data.relocations.remove(key);
                continue;
            }
            if (r.contains(ORIGINAL)) {
                var origin = r.getCompound(ORIGINAL);
                for (var visitor : server.getPlayerList().getPlayers()) {
                    if (visitor.level().dimension().location().toString().equals(origin.getString("Dimension"))
                            && visitor.distanceToSqr(origin.getDouble("HomeX"), origin.getDouble("HomeY"), origin.getDouble("HomeZ")) <= 36
                            && visitors.add(visitor.getUUID()) && !data.notifiedVisitors.contains(visitor.getUUID())) {
                        visitor.displayClientMessage(Component.translatable(PREFIX + "gone"), true);
                    }
                }
            }
            if (!r.getBoolean(MOVING)) continue;
            var host = server.getPlayerList().getPlayer(r.getUUID(HOST));
            var npc = StoryNpcService.actor(server, r);
            if (host == null || !host.isAlive()) {
                sendHome(server, r, npc, false);
            } else if (npc == null) {
                StoryNpcService.rejoinEscort(server, r, host);
            } else if (!NpcConversations.holds(npc) && !npc.isPassenger() && !npc.isLeashed()
                    && (npc.level() != host.level() || npc.distanceToSqr(TrueTransfurCompat.interactionBody(host)) > 48 * 48)) {
                BondedTeleportSafety.moveNearPlayer(npc, host);
            }
        }
        data.notifiedVisitors = visitors;
    }
}
