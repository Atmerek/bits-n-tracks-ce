package dev.qwxon.bitsntracks.content.suspension;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.qwxon.bitsntracks.BitsNTracks;
import dev.qwxon.bitsntracks.client.BntToolVisuals;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class BntBogieRenderer {
    public static final ResourceLocation TEXTURE = BitsNTracks.asResource("textures/block/bogie_suspension.png");
    public static final ResourceLocation LARGE_TEXTURE = BitsNTracks.asResource("textures/block/large_bogie_suspension.png");
    private static final int GHOST = 0x90000000 | BntToolVisuals.GOOD;
    private static final int REFUSED = 0x90000000 | BntToolVisuals.WARNING;

    private BntBogieRenderer() {
    }

    public static void renderGhost(KineticBlockEntity be, int facing, double drop, boolean fits, PoseStack ms, MultiBufferSource buffer) {
        boolean wide = BntSuspension.supportsWideBogie(be.getBlockState());
        if (!wide && !BntSuspension.supportsBogie(be.getBlockState()) || be.getLevel() == null) {
            return;
        }
        Axis axis = BntSuspension.axis(be.getBlockState());
        Vec3 away = BntSuspension.across(axis).scale(-1.0);
        Vec3 shift = Vec3.atLowerCornerOf(BntSuspension.armEnd(be.getLevel(), be.getBlockPos(), axis, facing).subtract(be.getBlockPos()));
        double spread = BntSuspension.mountedSpread(be.getBlockState());
        BntBogiePose pose = new BntBogiePose(BntSuspension.bogieSpan(be.getBlockState()) > 1, spread, 0.0, -spread, 0.0, drop, 0.0, 0.0);
        BntSuspensionParts.bogie(be, away, facing, wide, wide ? shift : Vec3.ZERO, pose, Vec3.ZERO,
            BntSuspensionParts.emitter(ms.last(), buffer, true, fits ? GHOST : REFUSED, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY));
    }
}
