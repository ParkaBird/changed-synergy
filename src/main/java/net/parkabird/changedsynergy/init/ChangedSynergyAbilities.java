package net.parkabird.changedsynergy.init;

import java.util.Collection;
import java.util.List;
import net.ltxprogrammer.changed.ability.AbstractAbility;
import net.ltxprogrammer.changed.ability.IAbstractChangedEntity;
import net.ltxprogrammer.changed.ability.SimpleCreateItemAbility;
import net.ltxprogrammer.changed.init.ChangedRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import net.parkabird.changedsynergy.ChangedSynergyMod;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid=ChangedSynergyMod.MOD_ID)
public final class ChangedSynergyAbilities {
    public static final DeferredRegister<AbstractAbility<?>> REGISTRY =
            ChangedRegistry.ABILITY.createDeferred(ChangedSynergyMod.MOD_ID);

    public static final RegistryObject<net.parkabird.changedsynergy.ability.SwordfishRushAbility> SWORDFISH_RUSH =
            REGISTRY.register("swordfish_rush", net.parkabird.changedsynergy.ability.SwordfishRushAbility::new);

    public static final RegistryObject<net.parkabird.changedsynergy.ability.GrizzlyClawsAbility> GRIZZLY_CLAWS =
            REGISTRY.register("grizzly_claws", net.parkabird.changedsynergy.ability.GrizzlyClawsAbility::new);

    public static final RegistryObject<net.parkabird.changedsynergy.ability.ManulCrouchRestAbility> MANUL_CROUCH_REST =
            REGISTRY.register("manul_crouch_rest", net.parkabird.changedsynergy.ability.ManulCrouchRestAbility::new);

    public static final RegistryObject<net.parkabird.changedsynergy.ability.InfuseLilyPadAbility> INFUSE_LILY_PAD =
            REGISTRY.register("infuse_lily_pad", net.parkabird.changedsynergy.ability.InfuseLilyPadAbility::new);

    public static final RegistryObject<net.parkabird.changedsynergy.ability.FireflyBioluminescenceAbility> FIREFLY_BIOLUMINESCENCE =
            REGISTRY.register("firefly_bioluminescence", net.parkabird.changedsynergy.ability.FireflyBioluminescenceAbility::new);

    /** Share the existing flight ability and its tuning without requiring Addon Plus. */
    public static AbstractAbility<?> wingFlap(){return ChangedRegistry.ABILITY.get().getValue(net.minecraft.resources.ResourceLocation.parse("changed_addon:wing_flap"));}

    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void removedAbilities(net.minecraftforge.registries.MissingMappingsEvent event){
        for(var mapping:event.<AbstractAbility<?>>getMappings(ChangedRegistry.ABILITY.get().getRegistryKey(),ChangedSynergyMod.MOD_ID)){
            switch (mapping.getKey().getPath()) {
                case "wing_flap" -> {
                    var original = wingFlap();
                    if (original == null) mapping.ignore();
                    else mapping.remap(original);
                }
                case "wall_climb", "charged_jump" -> mapping.ignore();
            }
        }
    }

    public static final RegistryObject<SimpleCreateItemAbility> SPIN_SILK =
            REGISTRY.register("spin_silk", () -> new SimpleCreateItemAbility(
                    () -> new ItemStack(Items.STRING, 4), 5.0F, 6.0F) {
                @Override
                public Collection<Component> getAbilityDescription(IAbstractChangedEntity entity) {
                    return List.of(Component.translatable("ability.changed_synergy.spin_silk.desc"));
                }
                @Override
                public void startUsing(IAbstractChangedEntity entity) {
                    super.startUsing(entity);
                    if (entity.getLevel().isClientSide) return;
                    var owner = entity.getEntity() instanceof net.minecraft.server.level.ServerPlayer player ? player
                            : net.parkabird.changedsynergy.compat.TrueTransfurCompat.bodyOwner(entity.getChangedEntity());
                    if (owner != null)
                        net.parkabird.changedsynergy.advancement.SynergyAdvancements.grant(owner,
                                net.parkabird.changedsynergy.advancement.SynergyAdvancements.SPIN_SILK);
                }
            });

    private ChangedSynergyAbilities() {}
}
