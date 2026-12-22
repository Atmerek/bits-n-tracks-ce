package dev.qwxon.bitsntracks.content;

import dev.qwxon.bitsntracks.access.BntWheelMountAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

public final class BntNarrowRoads {
    private static final String MOD = "offroadstepup";
    private static final boolean LOADED = ModList.get().isLoaded(MOD);
    private static final ResourceLocation CENTERED = ResourceLocation.fromNamespaceAndPath(MOD, "centered_wheel_mount");

    private BntNarrowRoads() {
    }

    public static boolean owns(BlockState state) {
        return LOADED && BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals(MOD);
    }

    public static boolean centered(BlockState state) {
        return LOADED && BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(CENTERED);
    }

    public static Vec3 centre(BlockEntity be, float radius, Vec3 current) {
        BlockState state = be.getBlockState();
        if (!(be instanceof BntWheelMountAccess access) || !owns(state) || !BntWheelMounts.is(be)) {
            return current;
        }
        Vec3 offset = BntWheelMounts.plotOffset(state, access);
        boolean centered = centered(state);
        if (offset.equals(Vec3.ZERO) && (!centered || access.bnt$getWheelSize() == BntWheelMounts.STOCK_SIZE)) {
            return current;
        }
        return Vec3.atCenterOf(be.getBlockPos()).add(offset).subtract(0.0, centered ? radius / 2.0 : 0.0, 0.0);
    }
}
