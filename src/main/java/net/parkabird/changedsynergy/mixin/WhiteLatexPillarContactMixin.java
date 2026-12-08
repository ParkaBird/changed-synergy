package net.parkabird.changedsynergy.mixin;

import net.ltxprogrammer.changed.block.WhiteLatexTransportInterface;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Marker interface mixin so ChangedSynergyMixinPlugin.postApply wraps
 * WhiteLatexTransportInterface.handlePlayerTick via WhiteLatexPillarContactHooks
 * (outside the mixin package, avoiding both Mixin 0.8.5 interface injector/static
 * method restrictions and IllegalClassLoadError).
 */
@Mixin(value = WhiteLatexTransportInterface.class, remap = false)
public interface WhiteLatexPillarContactMixin {}
