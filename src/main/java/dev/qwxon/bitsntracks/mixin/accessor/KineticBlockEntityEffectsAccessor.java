package dev.qwxon.bitsntracks.mixin.accessor;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticEffectHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = KineticBlockEntity.class, remap = false)
public interface KineticBlockEntityEffectsAccessor {
    @Accessor("effects")
    KineticEffectHandler bnt$getEffects();
}
