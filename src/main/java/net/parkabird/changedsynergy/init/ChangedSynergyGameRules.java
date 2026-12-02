package net.parkabird.changedsynergy.init;

import javax.annotation.Nullable;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModList;

/**
 * Runtime switches for Synergy features.
 *
 * <p>Feature rules deliberately hide or pause existing state instead of
 * deleting it. A server can therefore turn one system off temporarily and
 * resume it later without losing relationships or reputation.
 */
public final class ChangedSynergyGameRules {
    private static final java.util.List<Setting<?>> SETTINGS = new java.util.ArrayList<>();
    public static final GameRules.Key<GameRules.BooleanValue> NATIVE_ORIGINS =
            enabledByDefault("changedSynergyNativeOrigins", GameRules.Category.PLAYER);
    public static final GameRules.Key<GameRules.BooleanValue> NATIVE_PVP_REPUTATION =
            enabledByDefault("changedSynergyNativePvPReputation", GameRules.Category.PLAYER);
    public static final GameRules.Key<GameRules.BooleanValue> NPC_AI =
            enabledByDefault("changedSynergyNpcAI", GameRules.Category.MOBS);
    public static final GameRules.Key<GameRules.BooleanValue> NPC_DIALOGUE =
            enabledByDefault("changedSynergyNpcDialogue", GameRules.Category.MOBS);
    public static final GameRules.Key<GameRules.BooleanValue> NPC_EMOTES =
            enabledByDefault("changedSynergyNpcEmotes", GameRules.Category.MOBS);
    public static final GameRules.Key<GameRules.BooleanValue> FACTION_REPUTATION =
            enabledByDefault("changedSynergyFactionReputation", GameRules.Category.PLAYER);
    public static final GameRules.Key<GameRules.IntegerValue> INITIAL_FACTION_REPUTATION =
            register("changedSynergyInitialFactionReputation",
                    GameRules.Category.PLAYER, GameRules.IntegerValue.create(0), 0);
    public static final GameRules.Key<GameRules.BooleanValue> BOND_SYSTEM =
            enabledByDefault("changedSynergyBondSystem", GameRules.Category.MOBS);
    public static final GameRules.Key<GameRules.BooleanValue> FRIENDSHIP_SYSTEM =
            enabledByDefault("changedSynergyFriendshipSystem", GameRules.Category.MOBS);
    public static final GameRules.Key<GameRules.BooleanValue> TERRITORY_DISPLAY =
            enabledByDefault("changedSynergyTerritoryDisplay", GameRules.Category.MISC);
    public static final GameRules.Key<GameRules.BooleanValue> PERSONALITY_SYSTEM =
            enabledByDefault("changedSynergyPersonalitySystem", GameRules.Category.MOBS);
    public static final GameRules.Key<GameRules.BooleanValue> CREATURE_LIFE =
            enabledByDefault("changedSynergyCreatureLife", GameRules.Category.MOBS);
    public static final GameRules.Key<GameRules.BooleanValue> HYPNOSIS_QTE =
            enabledByDefault("changedSynergyHypnosisQte", GameRules.Category.PLAYER);
    public static final GameRules.Key<GameRules.BooleanValue> GRAB_QTE_ENHANCEMENTS =
            enabledByDefault("changedSynergyGrabQteEnhancements", GameRules.Category.PLAYER);
    public static final GameRules.Key<GameRules.BooleanValue> NO_CIVILIZATION_MODE =
            disabledByDefault("changedSynergyNoCivilizationMode", GameRules.Category.MISC);
    @Nullable
    public static final GameRules.Key<GameRules.BooleanValue> PERMANENT_TRANSFUR_RISK =
            ModList.get() != null && ModList.get().isLoaded("true_transfur")
                    ? disabledByDefault("changedSynergyPermanentTransfurRisk", GameRules.Category.PLAYER)
                    : null;

    private ChangedSynergyGameRules() {
    }

    public static void bootstrap() {
        // Static initialization performs registration.
    }

    /** Shared by the world-rules page and the server snapshot. Not a second settings store. */
    public record Setting<T extends GameRules.Value<T>>(String name, GameRules.Key<T> key, Object defaultValue) {
        public String value(GameRules rules) { return rules.getRule(key).serialize(); }
    }

    public static java.util.List<Setting<?>> settings() { return java.util.List.copyOf(SETTINGS); }

    private static <T extends GameRules.Value<T>> GameRules.Key<T> register(
            String name, GameRules.Category category, GameRules.Type<T> type, Object defaultValue) {
        GameRules.Key<T> key = GameRules.register(name, category, type);
        SETTINGS.add(new Setting<>(name, key, defaultValue));
        return key;
    }

    public static boolean enabled(
            Level level,
            GameRules.Key<GameRules.BooleanValue> rule) {
        if (level == null) {
            for (Setting<?> setting : SETTINGS) {
                if (setting.key().equals(rule) && setting.defaultValue() instanceof Boolean b) {
                    return b;
                }
            }
            return true;
        }
        return level.getGameRules().getBoolean(rule);
    }

    public static boolean noCivilizationMode(Level level) {
        return level != null && level.getGameRules().getBoolean(NO_CIVILIZATION_MODE);
    }

    /** TrueTransfur-only rule enabling random & low-reputation permanent transfur. */
    public static boolean permanentTransfurRisk(Level level) {
        return PERMANENT_TRANSFUR_RISK != null && level != null
                && level.getGameRules().getBoolean(PERMANENT_TRANSFUR_RISK);
    }

    /** Social contact remains available when either relationship system is active. */
    public static boolean socialSystemsEnabled(Level level) {
        return enabled(level, BOND_SYSTEM)
                || enabled(level, FRIENDSHIP_SYSTEM);
    }

    public static int initialFactionReputation(Level level) {
        if (level == null) return 0;
        return Math.max(-100, Math.min(100,
                level.getGameRules().getInt(INITIAL_FACTION_REPUTATION)));
    }

    private static GameRules.Key<GameRules.BooleanValue> enabledByDefault(
            String name,
            GameRules.Category category) {
        return register(name, category, GameRules.BooleanValue.create(true), true);
    }

    private static GameRules.Key<GameRules.BooleanValue> disabledByDefault(
            String name,
            GameRules.Category category) {
        return register(name, category, GameRules.BooleanValue.create(false), false);
    }
}
