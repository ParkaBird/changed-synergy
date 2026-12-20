package net.parkabird.changedsynergy.client;

import com.google.common.cache.CacheBuilder;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.entity.AbstractLatexFirefly;
import net.parkabird.changedsynergy.entity.FireflyGlowMode;
import net.parkabird.changedsynergy.network.FireflyGlowStatePacket;

@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID, value = Dist.CLIENT)
public final class FireflyGlowStateClient {
    // Keep the last sample on the actor ID. A player model can be rebuilt after a packet arrives.
    private record Sample(FireflyGlowMode mode, int phase, int receivedTick) {}
    private static final Map<Integer, Sample> SAMPLES =
            CacheBuilder.newBuilder().maximumSize(512).<Integer, Sample>build().asMap();

    private FireflyGlowStateClient() {}

    public static void receive(FireflyGlowStatePacket packet) {
        SAMPLES.put(packet.entityId(), new Sample(FireflyGlowMode.fromId(packet.modeId()),
                packet.phase(), Minecraft.getInstance().gui.getGuiTicks()));
    }

    public static float intensity(AbstractLatexFirefly firefly, float partialTick) {
        LivingEntity actor = firefly.getUnderlyingPlayer() != null ? firefly.getUnderlyingPlayer() : firefly;
        Sample sample = SAMPLES.get(actor.getId());
        if (sample == null) {
            int phase = FireflyGlowMode.phase(actor.level().getGameTime(), actor.getId());
            return FireflyGlowMode.computeGlowIntensity(firefly.getGlowMode(), phase + partialTick, 0);
        }
        int elapsed = Minecraft.getInstance().gui.getGuiTicks() - sample.receivedTick();
        return sample.mode().sampleIntensity(sample.phase(), elapsed + partialTick);
    }

    @SubscribeEvent
    public static void onLeave(net.minecraftforge.event.entity.EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide()) SAMPLES.remove(event.getEntity().getId());
    }

    @SubscribeEvent
    public static void onLevelUnload(net.minecraftforge.event.level.LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) SAMPLES.clear();
    }

    @SubscribeEvent
    public static void onClientLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        SAMPLES.clear();
    }
}
