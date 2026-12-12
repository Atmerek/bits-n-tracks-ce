package dev.qwxon.bitsntracks.mixin;

import com.kipti.bnb.content.kinetics.cogwheel_chain.behaviour.CogwheelChainBehaviour;
import com.kipti.bnb.content.kinetics.cogwheel_chain.behaviour.CogwheelChainBehaviourVisual;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.CogwheelChain;
import dev.qwxon.bitsntracks.client.BntChainRenderDecisions;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.types.BntCogwheelChainTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
    value = {CogwheelChainBehaviourVisual.class},
    remap = false
)
public abstract class CogwheelChainBehaviourVisualMixin {
    @Shadow
    private CogwheelChainBehaviour cogwheelChainBehaviour;

    @Shadow
    private void deleteInstance() {
        throw new AssertionError();
    }

    @Inject(
        method = {"update"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void bnt$onUpdate(float pt, CallbackInfo ci) {
        if (this.bnt$shouldHide()) {
            this.deleteInstance();
            ci.cancel();
        }
    }

    @Inject(
        method = {"updateLight"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void bnt$onUpdateLight(float pt, CallbackInfo ci) {
        if (this.bnt$shouldHide()) {
            this.deleteInstance();
            ci.cancel();
        }
    }

    @Unique
    private boolean bnt$shouldHide() {
        int decision = BntChainRenderDecisions.of(this.cogwheelChainBehaviour);
        if ((decision & BntChainRenderDecisions.TRACK_MODEL) != 0) {
            return true;
        }
        CogwheelChain chain = this.cogwheelChainBehaviour.getControlledChain();
        return chain != null && chain.getChainType() == BntCogwheelChainTypes.INDUSTRIAL_BELT_CHAIN.get()
            || (decision & BntChainRenderDecisions.FORCE_DYNAMIC) != 0;
    }
}
