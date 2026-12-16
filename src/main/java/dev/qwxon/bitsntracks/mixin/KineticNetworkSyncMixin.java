package dev.qwxon.bitsntracks.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
    value = {KineticNetwork.class},
    remap = false
)
public class KineticNetworkSyncMixin {
    @Shadow
    public Map<KineticBlockEntity, Float> members;

    @WrapOperation(
        method = {"sync"},
        at = @At(
            value = "INVOKE",
            target = "Ljava/util/Set;iterator()Ljava/util/Iterator;"
        ),
        require = 0
    )
    private Iterator<KineticBlockEntity> bnt$walkCopy(Set<KineticBlockEntity> walked, Operation<Iterator<KineticBlockEntity>> original) {
        return new ArrayList<>(walked).iterator();
    }

    @WrapOperation(
        method = {"sync"},
        at = @At(
            value = "INVOKE",
            target = "Lcom/simibubi/create/content/kinetics/KineticNetwork;updateFromNetwork(Lcom/simibubi/create/content/kinetics/base/KineticBlockEntity;)V"
        ),
        require = 0
    )
    private void bnt$skipDeparted(KineticNetwork network, KineticBlockEntity member, Operation<Void> original) {
        if (this.members.containsKey(member)) {
            original.call(network, member);
        }
    }
}
