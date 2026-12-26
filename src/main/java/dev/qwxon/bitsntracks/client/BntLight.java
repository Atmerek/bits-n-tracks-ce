package dev.qwxon.bitsntracks.client;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockAndTintGetter;
import org.jetbrains.annotations.Nullable;

public final class BntLight {
    private static final int BLOCK = 0x000000FF;
    private static final int SKY = 0x00FF0000;
    private static final int LEVELS = BLOCK | SKY;
    private static final float EDGE = 0.3F;

    private BntLight() {
    }

    public static int at(BlockAndTintGetter level, BlockPos pos) {
        return aboard(Sable.HELPER.getContainingClient(pos), LevelRenderer.getLightColor(level, pos));
    }

    public static int aboard(@Nullable ClientSubLevel vehicle, int light) {
        return vehicle == null ? light : vehicle.scaleLightColor(light);
    }

    public static int near(BlockAndTintGetter level, BlockPos cell, int sideX, int sideY, int sideZ) {
        int light = LevelRenderer.getLightColor(level, cell);
        light = beside(level, cell, light, sideX, Direction.WEST, Direction.EAST);
        light = beside(level, cell, light, sideY, Direction.DOWN, Direction.UP);
        light = beside(level, cell, light, sideZ, Direction.NORTH, Direction.SOUTH);
        if ((light & LEVELS) == 0) {
            for (Direction direction : Direction.values()) {
                light = brighter(light, LevelRenderer.getLightColor(level, cell.relative(direction)));
            }
        }
        return light;
    }

    public static int side(float value) {
        float offset = value - Math.round(value);
        return Math.abs(offset) < EDGE ? (offset > 0.0F ? 1 : 2) : 0;
    }

    public static int brighter(int first, int second) {
        return Math.max(first & BLOCK, second & BLOCK) | Math.max(first & SKY, second & SKY) | extra(first, second);
    }

    public static int between(int from, int to, float t) {
        int block = (int)Mth.lerp(t, from & BLOCK, to & BLOCK);
        int sky = (int)Mth.lerp(t, (from & SKY) >> 16, (to & SKY) >> 16);
        return block | sky << 16 | extra(from, to);
    }

    public static int extra(int first, int second) {
        return ((first & BLOCK) >= (second & BLOCK) ? first : second) & ~LEVELS;
    }

    public static int withExtra(int light, int extra) {
        return light & LEVELS | extra;
    }

    private static int beside(BlockAndTintGetter level, BlockPos cell, int light, int side, Direction below, Direction above) {
        return side == 0 ? light : brighter(light, LevelRenderer.getLightColor(level, cell.relative(side == 1 ? below : above)));
    }
}
