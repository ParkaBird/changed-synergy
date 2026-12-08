package net.parkabird.changedsynergy.compat;

import javax.annotation.Nullable;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.TransfurCause;
import net.ltxprogrammer.changed.entity.TransfurContext;
import net.ltxprogrammer.changed.entity.variant.TransfurVariant;
import net.ltxprogrammer.changed.init.ChangedGameRules;
import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fml.ModList;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.ai.InvoluntaryTransfurNegotiation;
import net.parkabird.changedsynergy.npc.CampMembershipData;
import net.parkabird.changedsynergy.origin.NativeOriginData;
import net.parkabird.changedsynergy.origin.NativeOriginService;

/**
 * Shared atomic pipeline for applying TrueTransfur permanent transfur rules
 * across voluntary high-friendship requests, camp rites, gamerule risk rolls,
 * and minimum-reputation confinement/surrender outcomes.
 */
public final class PermanentTransfurService {
    private PermanentTransfurService() {
    }

    public static boolean supportsPermanent() {
        if (!TrueTransfurCompat.supportsNativeOrigin()) {
            return false;
        }
        try {
            Class.forName("com.lugert.true_transfur.transfur.TransfurData")
                    .getMethod("setTransfurred", boolean.class);
            Class.forName("com.lugert.true_transfur.transfur.TransfurController")
                    .getMethod("setControlMode", ServerPlayer.class,
                            Class.forName("com.lugert.true_transfur.transfur.ControlMode"));
            Class.forName("com.lugert.true_transfur.transfur.TransfurCapabilities")
                    .getField("TRANSFUR_DATA");
            return true;
        } catch (ReflectiveOperationException | LinkageError e) {
            return false;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static boolean setTrueTransfurBackend(ServerPlayer player, boolean enabled) {
        if (!ModList.get().isLoaded("true_transfur")) {
            return !enabled;
        }
        try {
            var cap = (Capability) Class.forName("com.lugert.true_transfur.transfur.TransfurCapabilities")
                    .getField("TRANSFUR_DATA").get(null);
            Object state = player.getCapability(cap).resolve().orElse(null);
            if (state == null) {
                return false;
            }
            state.getClass().getMethod("setTransfurred", boolean.class).invoke(state, enabled);
            if (enabled) {
                Class mode = Class.forName("com.lugert.true_transfur.transfur.ControlMode");
                Class<?> controller = Class.forName("com.lugert.true_transfur.transfur.TransfurController");
                controller.getMethod("setControlMode", ServerPlayer.class, mode)
                        .invoke(null, player, Enum.valueOf(mode, "PLAYER"));
                if (!controller.getMethod("getControlMode", ServerPlayer.class)
                        .invoke(null, player).toString().equals("PLAYER")) {
                    return false;
                }
            }
            return Boolean.valueOf(enabled)
                    .equals(state.getClass().getMethod("isTransfurred").invoke(state));
        } catch (ReflectiveOperationException | LinkageError e) {
            return false;
        }
    }

    /**
     * Atomically commits a permanent TrueTransfur body on {@code player}, updating
     * NativeOriginService, SurvivalProtocol, and TrueTransfur capabilities, and
     * rolling everything back cleanly if any step rejects the transition.
     */
    public static boolean applyPermanentTransfur(
            ServerPlayer player,
            TransfurVariant<?> variant,
            @Nullable ChangedEntity source,
            TransfurCause cause,
            boolean skipAnimation) {
        if (player == null || variant == null || !player.isAlive() || player.isSpectator()
                || !supportsPermanent() || TrueTransfurCompat.isInstinctShell(player)) {
            return false;
        }

        var store = CampMembershipData.get(player.server);
        var playerCampData = store.player(player.getUUID());
        var previousCampData = playerCampData.copy();
        var origins = NativeOriginData.get(player.server);
        var previousIdentity = NativeOriginService.identity(player);
        var previousVariantInstance = ProcessTransfur.getPlayerTransfurVariant(player);
        String form = variant.getFormId().toString();

        try {
            TransfurContext context = source != null
                    ? TransfurContext.npcLatexHazard(source, cause)
                    : TransfurContext.hazard(cause);
            float progress = skipAnimation
                    || !player.level().getGameRules().getBoolean(ChangedGameRules.RULE_DO_TRANSFUR_ANIMATION.get())
                    ? 1.0F : 0.0F;

            playerCampData.remove("ReversibleForm");
            NativeOriginService.adoptNativeBody(player, variant);
            if (!SurvivalProtocolCompat.changeOrigin(player, form, () ->
                    TrueTransfurCompat.initializePersistentBody(player, variant, context, progress)
                            && setTrueTransfurBackend(player, true)
                            && TrueTransfurCompat.isPermanentPlayer(player))) {
                throw new IllegalStateException("Permanent transfur was rejected");
            }

            InvoluntaryTransfurNegotiation.abandonForVoluntaryBond(player);
            store.setDirty();
            NativeOriginService.syncPolicy(player.server);
            return true;
        } catch (RuntimeException e) {
            ChangedSynergyMod.LOGGER.warn("Permanent transfur rolled back for {}", player.getUUID(), e);
            if (previousIdentity == null) {
                origins.players.remove(player.getUUID());
            } else {
                origins.players.put(player.getUUID(), previousIdentity);
            }
            origins.setDirty();
            playerCampData.remove("PermanentForm");
            playerCampData.putString("ReversibleForm", form);
            setTrueTransfurBackend(player, false);
            if (previousVariantInstance == null) {
                ProcessTransfur.removePlayerTransfurVariant(player);
            }
            store.players.put(player.getUUID(), previousCampData);
            store.setDirty();
            NativeOriginService.syncPolicy(player.server);
            return false;
        }
    }
}
