package dev.qwxon.bitsntracks.client;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public record BntTrackSurface(
    double amount, double wake, double fling, double lift, double cling, double carry, int life, double bubbles, boolean exits
) {
    public static final BntTrackSurface GROUND = new BntTrackSurface(1.0, 0.0, 1.0, 1.0, 0.0, 0.0, 0, 0.0, false);
    public static final BntTrackSurface WATER = new BntTrackSurface(1.5, 0.2, 0.35, 1.0, 0.4, 0.7, 6, 0.05, true);

    public static BntTrackSurface of(BlockState ground) {
        return ground.is(Blocks.WATER) ? WATER : GROUND;
    }
}
