package net.parkabird.changedsynergy.mixin;

import java.util.function.Predicate;
import net.ltxprogrammer.changed.ability.AbstractAbilityInstance;
import net.ltxprogrammer.changed.entity.BasicPlayerInfo;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = ChangedEntity.class, remap = false)
public interface ChangedEntityAccess {
    @Invoker("registerAbility")
    <A extends AbstractAbilityInstance> A changedSynergy$registerAbility(
            Predicate<A> available, A instance);

    @Accessor("DATA_LOCAL_VARIANT_INFO")
    static EntityDataAccessor<BasicPlayerInfo> changedSynergy$appearanceData() {
        throw new AssertionError();
    }

    @Invoker("initializeBPI")
    void changedSynergy$initializeAppearance(BasicPlayerInfo info, RandomSource random);
}
