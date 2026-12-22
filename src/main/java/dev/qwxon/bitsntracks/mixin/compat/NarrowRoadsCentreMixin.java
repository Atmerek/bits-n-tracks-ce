package dev.qwxon.bitsntracks.mixin.compat;

import dev.qwxon.bitsntracks.content.BntNarrowRoads;
import dev.qwxon.bitsntracks.content.BntWheelMounts;
import dev.ryanhcode.offroad.content.blocks.wheel_mount.WheelMountBlockEntity;
import dev.ryanhcode.offroad.content.components.TireLike;
import dev.ryanhcode.offroad.index.OffroadDataComponents;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "dev.ryanhcode.offroad.content.blocks.wheel_mount.WheelMountBlockEntity", remap = false, priority = 1100)
public abstract class NarrowRoadsCentreMixin {
    @ModifyVariable(method = "computeMaxExtensionToTerrain", at = @At("STORE"), name = "wheelPosCenter", require = 0)
    private Vec3 bnt$probeCentre(Vec3 centre) {
        return bnt$narrowCentre(centre);
    }

    @ModifyVariable(method = "sable$physicsTick", at = @At("STORE"), name = "localPos", require = 0)
    private Vec3 bnt$forceCentre(Vec3 centre) {
        return bnt$narrowCentre(centre);
    }

    @Unique
    private Vec3 bnt$narrowCentre(Vec3 centre) {
        WheelMountBlockEntity mount = (WheelMountBlockEntity)(Object)this;
        TireLike tire = mount.getHeldItem().get(OffroadDataComponents.TIRE);
        return BntNarrowRoads.centre(mount, tire == null ? 0.0F : tire.radius() * BntWheelMounts.scale(mount), centre);
    }
}
