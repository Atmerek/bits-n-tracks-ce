package dev.qwxon.bitsntracks.mixin;

import com.kipti.bnb.content.kinetics.cogwheel_chain.behaviour.CogwheelChainBehaviour;
import dev.qwxon.bitsntracks.client.BntChainRenderDecisions;
import dev.qwxon.bitsntracks.content.BntVisualized;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
    value = {CogwheelChainBehaviour.class},
    remap = false
)
public abstract class CogwheelChainBehaviourRenderDecisionMixin {
    @Inject(
        method = {"rendersWhenVisualizationAvailable"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void bnt$forceDynamicRenderer(CallbackInfoReturnable<Boolean> cir) {
        CogwheelChainBehaviour self = (CogwheelChainBehaviour)(Object)this;
        BlockEntity be = self.getBlockEntity();
        if (BntVisualized.ownType(be)) {
            cir.setReturnValue(!BntVisualized.drawn(be));
            return;
        }
        if (BntChainRenderDecisions.rendersDynamic(self)) {
            cir.setReturnValue(true);
        }
    }
}
