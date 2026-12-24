package net.parkabird.changedsynergy.network;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Small client-side marker shared with the common grab mixin. Keeping this
 * class free of client-only Minecraft types also makes dedicated-server class
 * loading safe.
 */
public final class FriendlySocialHugState {
    private static final Map<Integer, Entry> ACTIVE = new ConcurrentHashMap<>();

    private FriendlySocialHugState() {
    }

    public static void clear() { ACTIVE.clear(); }

    public static void update(
            int grabberId,
            int grabbedId,
            boolean active,
            int durationTicks) {
        update(grabberId, grabbedId, active, durationTicks, false);
    }

    public static void update(
            int grabberId,
            int grabbedId,
            boolean active,
            int durationTicks,
            boolean allowFreeLook) {
        if (!active) {
            ACTIVE.remove(grabberId);
            return;
        }
        long durationNanos =
                Math.max(1L, Math.min(72000L, Math.abs((long)durationTicks))) * 50_000_000L;
        boolean locked = durationTicks < 0;
        ACTIVE.put(
                grabberId,
                new Entry(grabbedId, System.nanoTime() + durationNanos,
                        locked, locked && allowFreeLook));
    }

    public static boolean isActive(int grabberId, int grabbedId) {
        Entry entry = ACTIVE.get(grabberId);
        if (entry == null) {
            return false;
        }
        if (entry.expiresAtNanos() <= System.nanoTime()) {
            ACTIVE.remove(grabberId, entry);
            return false;
        }
        return entry.grabbedId() == grabbedId;
    }

    /** True for any non-QTE scripted hold (both rest-carry and Story NPC forced grabs). */
    public static boolean isLocked(int grabberId, int grabbedId) {
        Entry entry = ACTIVE.get(grabberId);
        return entry != null && entry.locked() && isActive(grabberId, grabbedId);
    }

    /** True only for companion bed-carry holds where the player may look around freely. */
    public static boolean allowsFreeLook(int grabberId, int grabbedId) {
        Entry entry = ACTIVE.get(grabberId);
        return entry != null && entry.freeLook() && isActive(grabberId, grabbedId);
    }

    /** True for non-QTE Story NPC holds whose camera must stay locked like normal Changed grabs. */
    public static boolean isCameraLockedGrab(int grabberId, int grabbedId) {
        Entry entry = ACTIVE.get(grabberId);
        return entry != null && entry.locked() && !entry.freeLook() && isActive(grabberId, grabbedId);
    }

    public static boolean isPlayHug(int grabberId, int grabbedId) {
        Entry entry = ACTIVE.get(grabberId);
        return entry != null && !entry.locked() && isActive(grabberId, grabbedId);
    }

    private record Entry(int grabbedId, long expiresAtNanos, boolean locked, boolean freeLook) {
    }
}
