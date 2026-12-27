package net.parkabird.changedsynergy.entity;

import net.ltxprogrammer.changed.entity.GenderedEntity;
import net.ltxprogrammer.changed.entity.TransfurCause;
import net.ltxprogrammer.changed.entity.beast.LatexMoth;
import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.ltxprogrammer.changed.util.Color3;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.parkabird.changedsynergy.ChangedSynergyMod;

@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID)
public abstract class AbstractLatexDragonfly extends LatexMoth implements GenderedEntity, WingFlapper {
    public static final int PRIMARY_COLOR = 0x2D2C34;
    public static final int SECONDARY_COLOR = 0x88D53F;
    private long flapStart = Long.MIN_VALUE;
    private boolean wasFlying;

    protected AbstractLatexDragonfly(EntityType<? extends AbstractLatexDragonfly> type, Level level) {
        super(type, level);
        // Previews skip finalizeSpawn. Wild individuals get Changed's synced hair palette there.
        entityData.get(DATA_LOCAL_VARIANT_INFO).setHairColor(Color3.fromInt(SECONDARY_COLOR));
    }

    public int themeColor() {
        return getBasicPlayerInfo().getHairColor().toInt() & 0xFFFFFF;
    }

    @Override
    public Color3 getTransfurColor(TransfurCause cause) {
        return Color3.fromInt(themeColor());
    }

    public void flapWings() {
        flapStart = level().getGameTime();
    }

    public float flapAge(float partialTick) {
        return flapStart == Long.MIN_VALUE ? Float.POSITIVE_INFINITY
                : level().getGameTime() - flapStart + partialTick;
    }

    // Changed owns flight permissions and hunger. Pick up the glide only on loss of powered flight.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        var variant = ProcessTransfur.getPlayerTransfurVariant(player);
        if (variant == null || !(variant.getChangedEntity() instanceof AbstractLatexDragonfly body)) return;
        boolean flying = body.wasFlying;
        body.wasFlying = player.getAbilities().flying && !player.isCreative() && !player.isSpectator();
        if (flying && !player.getAbilities().mayfly && !player.getAbilities().flying
                && player.getFoodData().getFoodLevel() <= 6 && variant.shouldApplyAbilities()
                && player.isAlive() && !player.onGround() && !player.isFallFlying()
                && !player.isInWaterOrBubble() && !player.isInLava() && !player.isPassenger()
                && !player.hasEffect(MobEffects.LEVITATION)) {
            player.startFallFlying();
        }
    }
}
