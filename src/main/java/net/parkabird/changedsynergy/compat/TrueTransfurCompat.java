package net.parkabird.changedsynergy.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.ltxprogrammer.changed.Changed;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.TransfurContext;
import net.ltxprogrammer.changed.entity.variant.TransfurVariant;
import net.ltxprogrammer.changed.entity.variant.TransfurVariantInstance;
import net.ltxprogrammer.changed.network.packet.SyncTransfurPacket;
import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.network.PacketDistributor;
import net.parkabird.changedsynergy.ai.ForcedFatalTransfurAccess;

/** Optional guard for TrueTransfur's lethal reverse-transfur interception. */
public final class TrueTransfurCompat {
    public static final ResourceLocation VOID_DIMENSION_ID =
            ResourceLocation.fromNamespaceAndPath("true_transfur", "void");

    private TrueTransfurCompat() {}

    /** True when the given dimension ID is TrueTransfur 2.1+'s Void mindscape dimension. */
    public static boolean isVoidDimensionId(@Nullable ResourceLocation id) {
        return VOID_DIMENSION_ID.equals(id);
    }

    /** True when the given dimension key is TrueTransfur 2.1+'s Void mindscape dimension. */
    public static boolean isVoidDimension(@Nullable ResourceKey<Level> dimension) {
        return dimension != null && isVoidDimensionId(dimension.location());
    }

    /** True when the given level is TrueTransfur 2.1+'s Void mindscape dimension. */
    public static boolean isInVoid(@Nullable Level level) {
        return level != null && isVoidDimension(level.dimension());
    }

    /** True when the given entity is currently inside TrueTransfur 2.1+'s Void dimension. */
    public static boolean isInVoid(@Nullable Entity entity) {
        return entity != null && isInVoid(entity.level());
    }

    /** True for TrueTransfur 2.1+'s Void boss entity (tagged {@code tt_boss}). */
    public static boolean isVoidBoss(@Nullable Entity entity) {
        return entity != null && entity.getTags().contains("tt_boss");
    }

    /** True for a player body abandoned by TrueTransfur 2.1+'s MindLoss system. */
    public static boolean isAbandonedPlayerBody(@Nullable Entity entity) {
        return entity != null && entity.getPersistentData().getBoolean("TrueTransfurBody");
    }

    /** Physical INSTINCT bodies carry these markers in the author's runtime. */
    public static boolean isInstinctBody(ChangedEntity entity) {
        return entity.getPersistentData().getBoolean("TrueTransfurControlled")
                && entity.getPersistentData().hasUUID("TrueTransfurOwner");
    }

    /** True when a ChangedEntity belongs to an external TrueTransfur runtime role (Instinct, MindLoss, Void Boss). */
    public static boolean isExternalSpecialBody(@Nullable ChangedEntity entity) {
        return entity != null && (isInstinctBody(entity)
                || isAbandonedPlayerBody(entity)
                || isVoidBoss(entity)
                || isInVoid(entity.level()));
    }

    /** Synched carrier UUID so clients render Instinct shells with the owner's player skin. */
    public interface InstinctOwnerState {
        @Nullable UUID changedSynergy$getInstinctOwner();
        void changedSynergy$setInstinctOwner(@Nullable UUID owner);
    }

    @Nullable
    public static UUID instinctOwnerUuid(@Nullable ChangedEntity entity) {
        if (entity == null) return null;
        if (entity.getUnderlyingPlayer() != null) return entity.getUnderlyingPlayer().getUUID();
        if (entity instanceof InstinctOwnerState state && state.changedSynergy$getInstinctOwner() != null) {
            return state.changedSynergy$getInstinctOwner();
        }
        return !entity.level().isClientSide() && isInstinctBody(entity)
                ? entity.getPersistentData().getUUID("TrueTransfurOwner")
                : null;
    }

    /** True when the player is currently hidden behind a TrueTransfur 2.x physical Instinct body. */
    public static boolean isInstinctShell(Player player) {
        return player instanceof ServerPlayer server && ModList.get().isLoaded("true_transfur")
                && InstinctApi.body != null && isInstinctControlled(server);
    }

    public static boolean isInstinctControlled(ServerPlayer player) {
        if (!ModList.get().isLoaded("true_transfur") || InstinctApi.mode == null) return false;
        try {
            return Boolean.TRUE.equals(InstinctApi.mode.invoke(null, player));
        } catch (ReflectiveOperationException | LinkageError exception) { return false; }
    }

    /** Resolves the actual controllable body without changing control mode. */
    public static LivingEntity interactionBody(ServerPlayer player) {
        if (isInstinctShell(player)) {
            try {
                Object result = InstinctApi.body.invoke(null, player);
                if (result instanceof Optional<?> optional
                        && optional.orElse(null) instanceof ChangedEntity body
                        && isInstinctBody(body) && body.isAlive() && !body.isRemoved()
                        && player.getUUID().equals(body.getPersistentData().getUUID("TrueTransfurOwner"))) {
                    return body;
                }
            } catch (ReflectiveOperationException | LinkageError exception) { /* Optional API changed. */ }
        }
        return player;
    }

    @Nullable
    public static ServerPlayer bodyOwner(ChangedEntity body) {
        if (body.getUnderlyingPlayer() instanceof ServerPlayer player) return player;
        if (!isInstinctBody(body) || body.getServer() == null) return null;
        UUID ownerId = body.getPersistentData().getUUID("TrueTransfurOwner");
        ServerPlayer owner = body.getServer().getPlayerList().getPlayer(ownerId);
        return owner != null && interactionBody(owner) == body ? owner : null;
    }

    private static final class InstinctApi {
        private static final Method active = method("TransfurController", "isTrueTransfurActive");
        private static final Method mode = method("TransfurController", "isInstinctControlled");
        private static final Method body = method("InstinctRuntime", "getControlledEntity");
        private static final Method controlModeGetter = method("TransfurController", "getControlMode");
        private static final Object reverseTransfurDeathConfig = reverseDeathFlag();
        private static final Class<?> controlModeEnum = controlModeType();
        private static final Method switchControlMode = controlModeEnum == null ? null : changeModeMethod(controlModeEnum);
        private static final Method setControlModeDirect = controlModeEnum == null ? null : directSetControlModeMethod(controlModeEnum);
        private static final Object playerControlMode = playerModeConstant(controlModeEnum);
        private static final Object transfurDataCapability = transfurDataCapability();
        private static final Method setTransfurredMethod = transfurDataMethod("setTransfurred", boolean.class);
        private static final Method isTransfurredMethod = transfurDataMethod("isTransfurred");
        // Optional TrueTransfur 2.1+ hooks (null cleanly on 2.0.x or when TrueTransfur is absent).
        private static final Field voidBypassReverse = field("com.lugert.true_transfur.voidworld.VoidService", "bypassReverse");
        private static final Method mindLossBypassing = staticMethod("com.lugert.true_transfur.mindloss.MindLoss", "bypassing");
        private static final Method mindLossIsLost = staticMethod("com.lugert.true_transfur.mindloss.MindLoss", "isLost", ServerPlayer.class);
        private static final Method mindLossPending = staticMethod("com.lugert.true_transfur.mindloss.MindLoss", "pending", ServerPlayer.class);
        private static final Method sanityIsLocked = staticMethod("com.lugert.true_transfur.need.SanityService", "isLocked", ServerPlayer.class);

        private static Method method(String type, String name) {
            return staticMethod("com.lugert.true_transfur.transfur." + type, name, ServerPlayer.class);
        }

        private static Method staticMethod(String className, String name, Class<?>... params) {
            try {
                return Class.forName(className).getMethod(name, params);
            } catch (ReflectiveOperationException | LinkageError exception) { return null; }
        }

        private static Field field(String className, String name) {
            try {
                return Class.forName(className).getField(name);
            } catch (ReflectiveOperationException | LinkageError exception) { return null; }
        }

        private static Object reverseDeathFlag() {
            try {
                return Class.forName("com.lugert.true_transfur.config.TrueTransfurConfig")
                        .getField("ENABLE_REVERSE_TRANSFUR_DEATH").get(null);
            } catch (ReflectiveOperationException | LinkageError exception) { return null; }
        }

        private static Class<?> controlModeType() {
            try {
                return Class.forName("com.lugert.true_transfur.transfur.ControlMode");
            } catch (ReflectiveOperationException | LinkageError exception) { return null; }
        }

        private static Method changeModeMethod(Class<?> modeType) {
            try {
                return Class.forName("com.lugert.true_transfur.transfur.TransfurController")
                        .getMethod("switchControlMode", ServerPlayer.class, modeType);
            } catch (ReflectiveOperationException | LinkageError exception) { return null; }
        }

        private static Method directSetControlModeMethod(Class<?> modeType) {
            try {
                return Class.forName("com.lugert.true_transfur.transfur.TransfurController")
                        .getMethod("setControlMode", ServerPlayer.class, modeType);
            } catch (ReflectiveOperationException | LinkageError exception) { return null; }
        }

        private static Object transfurDataCapability() {
            try {
                return Class.forName("com.lugert.true_transfur.transfur.TransfurCapabilities")
                        .getField("TRANSFUR_DATA").get(null);
            } catch (ReflectiveOperationException | LinkageError exception) { return null; }
        }

        private static Method transfurDataMethod(String name, Class<?>... params) {
            try {
                return Class.forName("com.lugert.true_transfur.transfur.TransfurData")
                        .getMethod(name, params);
            } catch (ReflectiveOperationException | LinkageError exception) { return null; }
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private static Object playerModeConstant(Class<?> modeType) {
            if (modeType == null) return null;
            try { return Enum.valueOf((Class)modeType, "PLAYER"); }
            catch (IllegalArgumentException | LinkageError exception) { return null; }
        }
    }

    static boolean supportsPermanentBackend() {
        return supportsNativeOrigin()
                && InstinctApi.transfurDataCapability != null
                && InstinctApi.setTransfurredMethod != null
                && InstinctApi.isTransfurredMethod != null
                && InstinctApi.setControlModeDirect != null
                && InstinctApi.controlModeGetter != null
                && InstinctApi.playerControlMode != null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static boolean isPermanentBackendEnabled(ServerPlayer player) {
        if (!ModList.get().isLoaded("true_transfur")
                || InstinctApi.transfurDataCapability == null
                || InstinctApi.isTransfurredMethod == null) {
            return false;
        }
        try {
            Object state = player.getCapability((net.minecraftforge.common.capabilities.Capability) InstinctApi.transfurDataCapability)
                    .resolve().orElse(null);
            return state != null && Boolean.TRUE.equals(InstinctApi.isTransfurredMethod.invoke(state));
        } catch (ReflectiveOperationException | LinkageError exception) {
            return false;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static boolean setPermanentBackend(ServerPlayer player, boolean enabled) {
        if (!ModList.get().isLoaded("true_transfur")) {
            return !enabled;
        }
        if (InstinctApi.transfurDataCapability == null
                || InstinctApi.setTransfurredMethod == null
                || InstinctApi.isTransfurredMethod == null) {
            return false;
        }
        try {
            Object state = player.getCapability((net.minecraftforge.common.capabilities.Capability) InstinctApi.transfurDataCapability)
                    .resolve().orElse(null);
            if (state == null) {
                return false;
            }
            InstinctApi.setTransfurredMethod.invoke(state, enabled);
            if (enabled) {
                if (InstinctApi.setControlModeDirect == null
                        || InstinctApi.controlModeGetter == null
                        || InstinctApi.playerControlMode == null) {
                    return false;
                }
                InstinctApi.setControlModeDirect.invoke(null, player, InstinctApi.playerControlMode);
                Object current = InstinctApi.controlModeGetter.invoke(null, player);
                if (current == null || !"PLAYER".equals(current.toString())) {
                    return false;
                }
            }
            return Boolean.valueOf(enabled).equals(InstinctApi.isTransfurredMethod.invoke(state));
        } catch (ReflectiveOperationException | LinkageError exception) {
            return false;
        }
    }

    public static boolean supportsSeparateInstinct() {
        return ModList.get().isLoaded("true_transfur")&&InstinctApi.body!=null&&InstinctApi.mode!=null;
    }
    /** Only control entry points use this; permanent-body and reversal guards retain their original policy. */
    public static boolean allowsInstinctControl(ServerPlayer player) {
        if(!net.parkabird.changedsynergy.origin.NativeOriginPolicy.allowsInstinct(player))return false;
        if(!net.parkabird.changedsynergy.origin.NativeOriginPolicy.allows(player))
            return ProcessTransfur.getPlayerTransfurVariantSafe(player).map(form->!form.isTemporaryFromSuit()).orElse(false);
        if(InstinctApi.active==null)return false;
        try{return Boolean.TRUE.equals(InstinctApi.active.invoke(null,player));}
        catch(ReflectiveOperationException|LinkageError exception){return false;}
    }

    /** An explicit backend identity, not the conservative reverse-transfur safety fallback. */
    public static boolean isPermanentPlayer(ServerPlayer player) {
        if (!ModList.get().isLoaded("true_transfur") || InstinctApi.active == null
                || !net.parkabird.changedsynergy.origin.NativeOriginPolicy.allows(player)) return false;
        try { return Boolean.TRUE.equals(InstinctApi.active.invoke(null, player))
                && ProcessTransfur.getPlayerTransfurVariantSafe(player)
                    .map(form -> !form.isTemporaryFromSuit()).orElse(false); }
        catch (ReflectiveOperationException | LinkageError exception) { return false; }
    }

    /** True while TrueTransfur 2.1+ intentionally strips a form for Void entry or MindLoss. */
    public static boolean isBypassingReversal() {
        if (!ModList.get().isLoaded("true_transfur")) return false;
        try {
            if (InstinctApi.voidBypassReverse != null && InstinctApi.voidBypassReverse.getBoolean(null)) {
                return true;
            }
            if (InstinctApi.mindLossBypassing != null
                    && Boolean.TRUE.equals(InstinctApi.mindLossBypassing.invoke(null))) {
                return true;
            }
        } catch (ReflectiveOperationException | LinkageError exception) {
            // Optional 2.1+ API absent or changed.
        }
        return false;
    }

    /** True while TrueTransfur 2.1+'s MindLoss state holds the player. */
    public static boolean isMindLost(@Nullable ServerPlayer player) {
        if (player == null || !ModList.get().isLoaded("true_transfur") || InstinctApi.mindLossIsLost == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(InstinctApi.mindLossIsLost.invoke(null, player));
        } catch (ReflectiveOperationException | LinkageError exception) {
            return false;
        }
    }

    /** True while TrueTransfur 2.1+'s MindLoss replacement is pending on the player. */
    public static boolean isMindLossPending(@Nullable ServerPlayer player) {
        if (player == null || !ModList.get().isLoaded("true_transfur") || InstinctApi.mindLossPending == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(InstinctApi.mindLossPending.invoke(null, player));
        } catch (ReflectiveOperationException | LinkageError exception) {
            return false;
        }
    }

    /** True while TrueTransfur 2.1+'s Void dimension or MindLoss sequence owns the player. */
    public static boolean isVoidOrMindLossActive(@Nullable ServerPlayer player) {
        return player != null && (isInVoid(player) || isMindLost(player) || isMindLossPending(player));
    }

    /** True during any TrueTransfur non-interactive sequence (Rebirth, Void dimension, or MindLoss). */
    public static boolean isNonInteractive(@Nullable ServerPlayer player) {
        return player != null && (isRebirthing(player) || isVoidOrMindLossActive(player));
    }

    /** True while TrueTransfur 2.1+'s Sanity episode locks the player in INSTINCT mode. */
    public static boolean isSanityLocked(@Nullable ServerPlayer player) {
        if (player == null || !ModList.get().isLoaded("true_transfur") || InstinctApi.sanityIsLocked == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(InstinctApi.sanityIsLocked.invoke(null, player));
        } catch (ReflectiveOperationException | LinkageError exception) {
            return false;
        }
    }

    public static boolean isTemporarySuit(@Nullable ServerPlayer player) {
        return player != null && ProcessTransfur.getPlayerTransfurVariantSafe(player)
                .map(TransfurVariantInstance::isTemporaryFromSuit)
                .orElse(false);
    }

    public static boolean isForcedFatalTransfur(@Nullable ServerPlayer player) {
        return player != null && ProcessTransfur.getPlayerTransfurVariantSafe(player)
                .map(variant -> variant instanceof ForcedFatalTransfurAccess access
                        && access.changedSynergy$isForcedFatal())
                .orElse(false);
    }

    /** The inspected 2.0 backend persists these three non-interactive rebirth stages. */
    public static boolean isRebirthing(ServerPlayer player) {
        if (!ModList.get().isLoaded("true_transfur")
                || !net.parkabird.changedsynergy.origin.NativeOriginPolicy.allows(player)) return false;
        return switch (player.getPersistentData().getCompound("TrueTransfurReborn").getString("Phase")) {
            case "FIGHTING", "FALLING_ASLEEP", "SLEEPING" -> true;
            default -> false;
        };
    }

    public static boolean blocksReversal(ServerPlayer player) {
        if (isBypassingReversal()) return false;
        if (net.parkabird.changedsynergy.npc.NpcRites.permanent(player)) return true;
        if (net.parkabird.changedsynergy.origin.NativeOriginService.isNative(player)
                && net.parkabird.changedsynergy.origin.NativeOriginService.enabled(player)) return true;
        if (!net.parkabird.changedsynergy.origin.NativeOriginPolicy.allows(player)) return false;
        if (!ModList.get().isLoaded("true_transfur")) return false;
        // Temporary suit variants are always exempt from lethal reverse-transfur
        // checks, even when TrueTransfur's permanent player flag is set.
        if (ProcessTransfur.getPlayerTransfurVariantSafe(player)
                .map(TransfurVariantInstance::isTemporaryFromSuit)
                .orElse(false)) return false;
        try {
            if (!(InstinctApi.reverseTransfurDeathConfig instanceof ForgeConfigSpec.BooleanValue flag))
                return ProcessTransfur.isPlayerTransfurred(player);
            if (!flag.get() || InstinctApi.active == null) return false;
            return Boolean.TRUE.equals(InstinctApi.active.invoke(null, player));
        } catch (ReflectiveOperationException | LinkageError exception) {
            // A changed TrueTransfur API must never turn a safe release into death.
            return ProcessTransfur.isPlayerTransfurred(player);
        }
    }

    /** Only the inspected backend API enables new irreversible origin choices. */
    public static boolean supportsNativeOrigin() {
        return ModList.get().isLoaded("true_transfur")
                && InstinctApi.active != null
                && InstinctApi.controlModeGetter != null;
    }

    /** Shared body initialization for a chosen native origin and a consenting permanent ritual. */
    public static boolean initializePersistentBody(ServerPlayer player,TransfurVariant<?> form,
            @Nullable TransfurContext context,float progress) {
        var instance=ProcessTransfur.setPlayerTransfurVariant(player,form,context,progress,true,
                variant->variant.willSurviveTransfur=true);
        if(instance==null||instance.getParent()!=form)return false;
        instance.willSurviveTransfur=true;
        instance.transfurProgression=instance.transfurProgressionO=progress;
        instance.setTemporaryForSuit(false);
        player.refreshDimensions();
        Changed.PACKET_HANDLER.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->player),SyncTransfurPacket.Builder.of(player));
        return true;
    }

    public static void ensurePlayerControl(ServerPlayer player) {
        if (!supportsNativeOrigin()
                || InstinctApi.mode == null
                || InstinctApi.switchControlMode == null
                || InstinctApi.playerControlMode == null) return;
        try {
            if (Boolean.TRUE.equals(InstinctApi.mode.invoke(null, player))) {
                InstinctApi.switchControlMode.invoke(null, player, InstinctApi.playerControlMode);
            }
        } catch (ReflectiveOperationException | LinkageError exception) {
            // Unknown APIs never drive the player from this optional bridge.
        }
    }

    /** Temporary suits end normally without triggering TrueTransfur's lethal reversal. */
    public static void clearTemporarySuit(ServerPlayer player) {
        TransfurVariantInstance<?> current = ProcessTransfur.getPlayerTransfurVariant(player);
        if (current == null || !current.isTemporaryFromSuit()) return;
        if (blocksReversal(player)) keepForm(player, current);
        else ProcessTransfur.removePlayerTransfurVariant(player);
    }

    /** Used only when no prior form can be restored safely. */
    public static void removeOrKeepForm(ServerPlayer player) {
        if (blocksReversal(player)) {
            ProcessTransfur.getPlayerTransfurVariantSafe(player)
                    .ifPresent(current -> keepForm(player, current));
        } else if (ProcessTransfur.isPlayerTransfurred(player)) {
            ProcessTransfur.removePlayerTransfurVariant(player);
        }
    }

    private static void keepForm(ServerPlayer player, TransfurVariantInstance<?> current) {
        if (!current.isTemporaryFromSuit()) return;
        current.setTemporaryForSuit(false);
        Changed.PACKET_HANDLER.send(
                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                SyncTransfurPacket.Builder.of(player));
    }
}
