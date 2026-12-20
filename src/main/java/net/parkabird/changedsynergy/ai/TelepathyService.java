package net.parkabird.changedsynergy.ai;

import net.ltxprogrammer.changed.entity.variant.TransfurVariantInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.parkabird.changedsynergy.ChangedSynergyConfig;
import net.parkabird.changedsynergy.ChangedSynergyMod;

/** Permanent, save-local understanding of the latex telepathic network. */
public final class TelepathyService {
    private static final String ROOT = "ChangedSynergyTelepathy";
    private static final String TRANSFUR_COUNT = "CompletedTransfurs";
    private static final String UNLOCKED = "UnderstandsNetwork";
    private static final ResourceLocation ADVANCEMENT =
            ResourceLocation.fromNamespaceAndPath(
                    ChangedSynergyMod.MOD_ID, "telepathy");

    private TelepathyService() {
    }

    public static boolean canUnderstand(ServerPlayer player) {
        return enabled() && data(player).getBoolean(UNLOCKED);
    }

    public static boolean enabled() {
        return ChangedSynergyConfig.COMMON.telepathyEnabled.get();
    }

    public static boolean isEligibleTransfur(
            boolean hasInstance, boolean temporaryFromSuit, boolean willSurviveTransfur) {
        return hasInstance && !temporaryFromSuit && willSurviveTransfur;
    }

    public static void recordCompletedTransfur(
            ServerPlayer player,
            TransfurVariantInstance<?> instance) {
        if (!enabled()
                || instance == null
                || !isEligibleTransfur(true, instance.isTemporaryFromSuit(), instance.willSurviveTransfur)) {
            return;
        }
        CompoundTag data = data(player);
        int count = Math.min(1_000_000, data.getInt(TRANSFUR_COUNT) + 1);
        data.putInt(TRANSFUR_COUNT, count);
        int required = ChangedSynergyConfig.COMMON.telepathyUnlockTransfurs.get();
        if (required > 0 && count >= required) {
            unlock(player);
        }
    }

    public static int getTransfurCount(ServerPlayer player) {
        return data(player).getInt(TRANSFUR_COUNT);
    }

    public static boolean isUnlocked(ServerPlayer player) {
        return data(player).getBoolean(UNLOCKED);
    }

    public static void grant(ServerPlayer player) {
        CompoundTag data = data(player);
        data.putBoolean(UNLOCKED, true);
        grantAdvancement(player);
    }

    public static void revoke(ServerPlayer player) {
        CompoundTag data = data(player);
        data.putBoolean(UNLOCKED, false);
        data.putInt(TRANSFUR_COUNT, 0);
        var advancement = player.server.getAdvancements().getAdvancement(ADVANCEMENT);
        if (advancement != null) {
            player.getAdvancements().revoke(advancement, "understand");
        }
    }

    public static void restoreAdvancement(ServerPlayer player) {
        if (canUnderstand(player)) {
            grantAdvancement(player);
        }
    }

    public static void copyPlayerData(
            ServerPlayer original,
            ServerPlayer clone) {
        CompoundTag source = data(original);
        if (!source.isEmpty()) {
            PlayerPersistentData.get(clone).put(ROOT, source.copy());
        }
    }

    private static void unlock(ServerPlayer player) {
        CompoundTag data = data(player);
        boolean firstUnlock = !data.getBoolean(UNLOCKED);
        data.putBoolean(UNLOCKED, true);
        grantAdvancement(player);
        if (firstUnlock) {
            player.sendSystemMessage(
                    net.minecraft.network.chat.Component.translatable(
                            "message.changed_synergy.telepathy.unlocked"));
        }
    }

    private static void grantAdvancement(ServerPlayer player) {
        var advancement =
                player.server.getAdvancements().getAdvancement(ADVANCEMENT);
        if (advancement != null) {
            player.getAdvancements().award(advancement, "understand");
        }
    }

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag persisted = PlayerPersistentData.get(player);
        if (!persisted.contains(ROOT, Tag.TAG_COMPOUND)) {
            persisted.put(ROOT, new CompoundTag());
        }
        return persisted.getCompound(ROOT);
    }

}
