package net.parkabird.changedsynergy.origin;

import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Server-derived policy also used by optional TrueTransfur presentation hooks. */
public final class NativeOriginPolicy {
    private NativeOriginPolicy() {}
    public static boolean clientSelective;
    public static Set<UUID> clientNatives = Set.of();
    // Null only until the first policy packet. An empty set is an explicit denial for everyone.
    public static Set<UUID> clientInstincts;
    public static Set<UUID> clientReversibleRites = Set.of();
    static boolean reversibleBody(ServerPlayer player) {
        return net.parkabird.changedsynergy.npc.NpcRites.reversible(player)
                || net.parkabird.changedsynergy.ai.InvoluntaryTransfurNegotiation.humanSharingSubjectBody(player);
    }

    public static boolean allows(Player player) {
        if (player instanceof ServerPlayer server)
            return !reversibleBody(server)
                    && (!NativeOriginService.enabled(server) || NativeOriginService.isNative(server)
                        || net.parkabird.changedsynergy.npc.NpcRites.permanent(server));
        return player != null && !clientReversibleRites.contains(player.getUUID()) && (!clientSelective || clientNatives.contains(player.getUUID()));
    }
    /** Control permission is independent of permanent identity and reversal/rebirth permission. */
    public static boolean allowsInstinct(Player player) {
        if(player instanceof ServerPlayer server) {
            if (net.parkabird.changedsynergy.ai.InvoluntaryTransfurNegotiation.sharingSubjectBody(server)) return false;
            var identity=NativeOriginService.identity(server);
            return allows(server)||net.parkabird.changedsynergy.ChangedSynergyConfig.COMMON.allowHumanOriginInstinct.get()
                    &&identity!=null&&identity.state.equals("human")
                    &&net.parkabird.changedsynergy.compat.TrueTransfurCompat.supportsSeparateInstinct();
        }
        // The server also excludes shared bodies when the origin picker is disabled.
        return player != null && (clientInstincts == null || clientInstincts.contains(player.getUUID()));
    }
}
