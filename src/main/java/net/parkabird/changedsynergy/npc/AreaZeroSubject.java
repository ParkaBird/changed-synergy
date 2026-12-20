package net.parkabird.changedsynergy.npc;

import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.beast.CustomLatexEntity;
import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.minecraft.core.BlockPos;
import net.ltxprogrammer.changed.init.ChangedBlocks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.parkabird.changedsynergy.ai.*;
import net.parkabird.changedsynergy.compat.TrueTransfurCompat;

/** One containment lock and one returning actor per Area Zero. */
public final class AreaZeroSubject {
    public static final String ID = "changed_synergy:area_zero_x112";
    public static final String SPECIES = "changed:custom_latex";
    private static final String UNLOCKED = "ContainmentUnlocked";
    static final String RETURN_AT = "SubjectReturnAt";

    private AreaZeroSubject() {}

    public static boolean isSubject(ChangedEntity mob) {
        return mob instanceof CustomLatexEntity && mob.getUnderlyingPlayer() == null
                && ID.equals(mob.getPersistentData().getCompound(StoryNpcService.DATA).getString("Profile"));
    }

    public static void upgradeResident(CompoundTag r) {
        if (!"area_zero".equals(r.getString("Template")) || r.getBoolean("Character")) return;
        // A moved template kept the earlier LocalPos. Its old resolved origin is three blocks west.
        if (r.getBoolean("Resolved") && r.getInt("PlacementRotation") == 0
                && Math.abs(r.getDouble("HomeX") - r.getDouble("MinX") - 53.844094) < .001) {
            r.putDouble("MinX", r.getDouble("MinX") + 3);
            r.putDouble("MaxX", r.getDouble("MaxX") + 3);
            r.putLong("PlacementOrigin", BlockPos.of(r.getLong("PlacementOrigin")).east(3).asLong());
        }
        r.putBoolean("Character", true);
        r.putBoolean("Camp", false);
        r.putBoolean("ReserveOnly", false);
    }

    static void upgradeRecord(CompoundTag record) {
        if (!record.getString("Key").startsWith("resident:" + SPECIES + "#")) return;
        var forge = record.getCompound("Snapshot").getCompound("ForgeData");
        var resident = forge.getCompound(StructureResidentGoal.DATA);
        if (!"area_zero".equals(resident.getString("Template")) || !resident.getBoolean("Resolved")) return;
        upgradeResident(resident);
        String home = record.getString("Dimension") + ":" + BlockPos.of(resident.getLong("PlacementOrigin")).asLong();
        record.putString("HomeKey", home);
        record.putDouble("MinX", resident.getDouble("MinX"));
        record.putDouble("MaxX", resident.getDouble("MaxX"));
        record.putString("Key", ID + "@" + home);
        record.putString("Profile", ID);
        record.remove("Resident");
        record.remove("SmallCamp");
        var tag = forge.getCompound(StoryNpcService.DATA);
        tag.putString("Profile", ID);
        tag.putString("Key", record.getString("Key"));
        forge.put(StoryNpcService.DATA, tag);
    }

    public static boolean pendingTransfer(ChangedEntity npc) {
        return npc.getPersistentData().contains(RETURN_AT);
    }

    static boolean unlocked(ChangedEntity npc) {
        if (!(npc.level() instanceof ServerLevel level)) return false;
        var store = StoryNpcData.get(level.getServer());
        var record = store.records.get(StoryNpcService.key(npc));
        if (record == null) return false;
        if (record.getBoolean(UNLOCKED)) return true;
        var r = npc.getPersistentData().getCompound(StructureResidentGoal.DATA);
        if (!r.getBoolean("Resolved") || !NaturalCampService.inHomeDimension(npc)) return false;
        var origin = BlockPos.of(r.getLong("PlacementOrigin"));
        var keypad = origin.offset(50, 28, 67);
        boolean open = false;
        if (level.hasChunkAt(keypad)) {
            var state = level.getBlockState(keypad);
            open = state.is(ChangedBlocks.KEYPAD.get())
                    && state.getOptionalValue(BlockStateProperties.POWERED).orElse(false);
        }
        for (int x = 51; !open && x <= 52; x++) for (int y = 27; !open && y <= 28; y++) {
            var pos = origin.offset(x, y, 68);
            if (!level.hasChunkAt(pos)) continue;
            var state = level.getBlockState(pos);
            open = !state.is(ChangedBlocks.LAB_DOOR.get())
                    || state.getOptionalValue(BlockStateProperties.OPEN).orElse(false);
        }
        if (open) {
            record.putBoolean(UNLOCKED, true);
            store.setDirty();
        }
        return open;
    }

    static void failed(ServerPlayer player) {
        player.displayClientMessage(Component.translatable("npc.changed_synergy.area_zero_x112.failed"), true);
    }

    public static boolean canShare(ChangedEntity npc, ServerPlayer player) {
        return isSubject(npc) && !pendingTransfer(npc) && PlayerControlLocks.canInteract(player)
                && !TrueTransfurCompat.isInstinctShell(player) && !TrueTransfurCompat.isNonInteractive(player)
                && !TakeoverService.carrying(npc) && InvoluntaryTransfurNegotiation.canStartSharedBody(player)
                && !InvoluntaryTransfurNegotiation.isReleaseParticipant(player)
                && !ProcessTransfur.getPlayerTransfurVariantSafe(player).map(v -> v.isTemporaryFromSuit()).orElse(false)
                && (ProcessTransfur.isPlayerTransfurred(player) || NpcRites.canCopy(npc, player));
    }

    public static void afterRelease(ChangedEntity npc) {
        if (!isSubject(npc) || !(npc.level() instanceof ServerLevel level)) return;
        boolean far = !NaturalCampService.inHomeDimension(npc)
                || npc.position().distanceToSqr(NaturalCampService.homeAnchor(npc)) > 32 * 32;
        if (far) npc.getPersistentData().putLong(RETURN_AT, level.getServer().overworld().getGameTime() + 60);
        else NaturalCampService.markWantsStation(npc);
    }

    static void tick(ChangedEntity npc, ServerLevel level) {
        var tag = npc.getPersistentData();
        if (tag.contains(RETURN_AT)) {
            if (level.getServer().overworld().getGameTime() >= tag.getLong(RETURN_AT)
                    && !npc.isPassenger() && !npc.isVehicle() && !npc.isLeashed()
                    && !CreatureGrabService.isGrabberBusy(npc) && !NpcConversations.holds(npc)) {
                npc.discard();
            }
        } else if (!tag.getBoolean(UNLOCKED) && unlocked(npc)) {
            tag.putBoolean(UNLOCKED, true);
        }
    }
}
