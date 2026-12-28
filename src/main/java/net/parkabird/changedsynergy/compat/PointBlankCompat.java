package net.parkabird.changedsynergy.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.parkabird.changedsynergy.ChangedSynergyMod;

/** Point Blank broadcasts animation transitions but keeps no server-side reload timer. */
public final class PointBlankCompat {
    private static final int RELOAD_TIMEOUT_TICKS = 30 * 20;
    private static Class<?> gun;
    private static Method stackId;
    private static Field simplifiedState;
    private static final Map<ServerPlayer, Map<UUID, Long>> RELOADS = new WeakHashMap<>();

    private PointBlankCompat() {}

    static void initialize() {
        try {
            ClassLoader loader = PointBlankCompat.class.getClassLoader();
            gun = Class.forName("com.vicmatskiv.pointblank.item.GunItem", false, loader);
            stackId = gun.getMethod("getItemStackId", ItemStack.class);
            Field state = Class.forName("com.vicmatskiv.pointblank.network.MainHeldSimplifiedStateSyncRequest",
                    false, loader).getDeclaredField("simplifiedState");
            state.setAccessible(true);
            simplifiedState = state;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            ChangedSynergyMod.LOGGER.warn("Point Blank firearm support is incomplete", e);
        }
    }

    static boolean isGun(ItemStack stack) {
        return gun != null && gun.isInstance(stack.getItem());
    }

    private static UUID gunId(ItemStack stack) throws ReflectiveOperationException {
        return isGun(stack) ? (UUID) stackId.invoke(null, stack) : null;
    }

    // Called on the server thread only after Point Blank validates a unique held gun.
    public static void onState(ServerPlayer player, UUID id, Object packet) {
        if (simplifiedState == null) return;
        try {
            if (simplifiedState.get(packet) instanceof Enum<?> state && "RELOAD".equals(state.name())) {
                var reloads = RELOADS.computeIfAbsent(player, ignored -> new HashMap<>());
                prune(player, reloads);
                reloads.put(id, player.level().getGameTime() + RELOAD_TIMEOUT_TICKS);
            } else {
                var reloads = RELOADS.get(player);
                if (reloads != null) {
                    reloads.remove(id);
                    if (reloads.isEmpty()) RELOADS.remove(player);
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            ChangedSynergyMod.LOGGER.debug("Could not read Point Blank animation", e);
        }
    }

    // Only the two current gun IDs matter. Expire interrupted animations even if IDLE never arrived.
    private static void prune(ServerPlayer player, Map<UUID, Long> reloads) throws ReflectiveOperationException {
        long now = player.level().getGameTime();
        UUID main = gunId(player.getMainHandItem());
        UUID off = gunId(player.getOffhandItem());
        reloads.entrySet().removeIf(entry -> entry.getValue() <= now
                || !entry.getKey().equals(main) && !entry.getKey().equals(off));
    }

    static boolean isReloading(ServerPlayer player) {
        if (simplifiedState == null) return false;
        var reloads = RELOADS.get(player);
        if (reloads == null) return false;
        try {
            prune(player, reloads);
            if (!reloads.isEmpty()) return true;
            RELOADS.remove(player);
        } catch (ReflectiveOperationException | RuntimeException e) {
            ChangedSynergyMod.LOGGER.debug("Could not check Point Blank reload", e);
        }
        return false;
    }
}
