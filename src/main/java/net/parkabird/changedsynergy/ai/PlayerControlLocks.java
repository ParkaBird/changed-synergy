package net.parkabird.changedsynergy.ai;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.compat.TrueTransfurCompat;
import net.parkabird.changedsynergy.origin.NativeOriginService;

/** Shared player control-availability gate across menus, packets, commands, and dialogue. */
@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID)
public final class PlayerControlLocks {
    private PlayerControlLocks() {
    }

    // Forge fires ItemTossEvent after removing the stack. Cancel only after it is back in a slot.
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onToss(ItemTossEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)
                || !(TakeoverService.active(player) || WhiteLatexPillarGrabService.isGrabbed(player))) return;
        var stack = event.getEntity().getItem();
        var inventory = player.getInventory();
        if (stack.isEmpty()) return;
        int slot = inventory.getItem(inventory.selected).isEmpty()
                ? inventory.selected : inventory.getSlotWithRemainingSpace(stack);
        int limit = Math.min(stack.getMaxStackSize(), inventory.getMaxStackSize());
        if (stack.getCount() > limit) return;
        if (slot < 0 || inventory.getItem(slot).getCount() + stack.getCount() > limit) {
            slot = inventory.getFreeSlot();
        }
        if (slot < 0) return; // Preserve overflow drops, e.g. a reward with a full inventory.
        inventory.add(slot, stack);
        if (stack.isEmpty()) event.setCanceled(true);
        inventory.setChanged();
        player.containerMenu.broadcastChanges();
    }

    public static boolean canInteract(Player player) {
        return player != null
                && player.isAlive()
                && !player.isRemoved()
                && !player.isSpectator()
                && !(player instanceof ServerPlayer serverPlayer && isControlLocked(serverPlayer));
    }

    /** True only for Synergy-owned control locks (excluding TrueTransfur Void/MindLoss state). */
    public static boolean isSynergyLocked(ServerPlayer player) {
        return TakeoverService.active(player)
                || HypnosisQteService.isPlayerControlLocked(player)
                || WhiteLatexPillarGrabService.isGrabbed(player)
                || NativeOriginService.pending(player);
    }

    public static boolean isControlLocked(ServerPlayer player) {
        return isSynergyLocked(player)
                || TrueTransfurCompat.isVoidOrMindLossActive(player);
    }
}
