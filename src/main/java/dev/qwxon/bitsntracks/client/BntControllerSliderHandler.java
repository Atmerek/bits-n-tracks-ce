package dev.qwxon.bitsntracks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBox;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import dev.engine_room.flywheel.lib.transform.TransformStack;
import dev.qwxon.bitsntracks.content.suspension.BntSuspensionControllerBlock;
import dev.qwxon.bitsntracks.content.suspension.BntSuspensionControllerBlockEntity;
import dev.qwxon.bitsntracks.content.suspension.BntSuspensionControllerBlockEntity.Channel;
import dev.qwxon.bitsntracks.interaction.BntControllerSliderPayload;
import dev.simulated_team.simulated.index.SimClickInteractions;
import dev.simulated_team.simulated.util.hold_interaction.BlockHoldInteraction;
import java.util.List;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.gui.UIRenderHelper;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.math.VecHelper;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

public class BntControllerSliderHandler extends BlockHoldInteraction {
    public static final BntControllerSliderHandler INSTANCE = SimClickInteractions.register(new BntControllerSliderHandler());

    private static final int MAX = BntSuspensionControllerBlockEntity.MAX_SETTING;
    private static final int MILESTONE_INTERVAL = 4;
    private static final int MILESTONE_SIZE = 4;
    private static final int STEP = 2;
    private static final int BAR_LENGTH = (MAX + 1) * STEP + 1 + (MAX / MILESTONE_INTERVAL + 1) * MILESTONE_SIZE;
    private static final int TITLE_COLOR = 0xDDDDDD;
    private static final int CURSOR_TEXT_COLOR = 0x442000;
    private static final AABB BOX = new AABB(Vec3.ZERO, Vec3.ZERO).inflate(0.5).contract(0.0, 0.0, -0.5).move(0.0, 0.0, -0.125);

    private Channel channel = Channel.HEIGHT;
    private int setting = BntSuspensionControllerBlockEntity.NEUTRAL_SETTING;
    private float value;
    private int ticksHeld;
    private BntSuspensionControllerBlockEntity hovered;

    public static void init() {
    }

    public void startHold(Level level, Player player, BlockPos pos, Channel channel) {
        if (!(level.getBlockEntity(pos) instanceof BntSuspensionControllerBlockEntity be)) {
            return;
        }
        this.channel = channel;
        this.setting = be.setting(channel);
        this.value = this.setting / (float)MAX;
        this.ticksHeld = 0;
        super.startHold(level, player, pos);
    }

    @Override
    public boolean activeTick(Level level, LocalPlayer player) {
        BlockPos pos = this.getInteractionPos();
        if (pos == null
            || !(level.getBlockEntity(pos) instanceof BntSuspensionControllerBlockEntity be)
            || be.taken(this.channel)
            || !BlockHoldInteraction.inInteractionRange(player, pos.getCenter(), 0.0)) {
            return true;
        }
        this.ticksHeld++;
        return false;
    }

    @Override
    public boolean activeOnMouseMove(double yaw, double pitch) {
        this.value = Math.clamp(this.value - (float)(pitch / 180.0), 0.0F, 1.0F);
        int next = Math.round(this.value * MAX);
        if (next != this.setting) {
            this.setting = next;
            PacketDistributor.sendToServer(new BntControllerSliderPayload(this.getInteractionPos(), this.channel.ordinal(), next));
            float soundPitch = Mth.lerp(next / (float)MAX, 1.15F, 1.5F);
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(AllSoundEvents.SCROLL_VALUE.getMainEvent(), soundPitch, 0.25F));
        }
        return true;
    }

    @Override
    public void clientTick(Level level, LocalPlayer player) {
        BntSuspensionControllerBlockEntity target = null;
        Channel slot = null;
        HitResult hit = Minecraft.getInstance().hitResult;
        if (level != null && hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK
            && level.getBlockEntity(blockHit.getBlockPos()) instanceof BntSuspensionControllerBlockEntity be) {
            BlockPos pos = blockHit.getBlockPos();
            target = be;
            slot = be.slotAt(blockHit.getLocation().subtract(pos.getX(), pos.getY(), pos.getZ()));
        }
        if (this.isActive() && level != null && this.getInteractionPos() != null
            && level.getBlockEntity(this.getInteractionPos()) instanceof BntSuspensionControllerBlockEntity held) {
            target = held;
            slot = this.channel;
        }
        if (this.hovered != null && this.hovered != target) {
            this.hovered.hoveredSlot = null;
        }
        this.hovered = target;
        if (target == null) {
            return;
        }
        target.hoveredSlot = slot;
        if (slot != null) {
            this.highlight(level, target, slot);
        }
    }

    private void highlight(Level level, BntSuspensionControllerBlockEntity be, Channel slot) {
        BlockPos pos = be.getBlockPos();
        BlockState state = be.getBlockState();
        if (!state.hasProperty(BntSuspensionControllerBlock.FACING)) {
            return;
        }
        ValueBox box = new ValueBox(slot.label(), BOX, pos, state).passive(false).wideOutline();
        Outliner.getInstance()
            .showOutline(List.of(pos, slot), box.transform(new Slot(be, slot)))
            .highlightFace(state.getValue(BntSuspensionControllerBlock.FACING));
    }

    @Override
    public void renderOverlay(GuiGraphics graphics, int width, int height, boolean hideGui) {
        if (hideGui) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        float partialTicks = AnimationTickHolder.getPartialTicks();
        Component title = this.channel.label();
        int panelWidth = Math.max(font.width(title), 16) + 10;
        int centreX = width / 2 + 20 + panelWidth / 2;
        int centreY = height / 2;
        int panelTop = centreY - BAR_LENGTH / 2 - 18;
        int panelHeight = BAR_LENGTH + 26;
        double fadeIn = Mth.clamp((this.ticksHeld + partialTicks) / 4.0, 0.0, 1.0);
        int fadeWidth = (int)(panelWidth * fadeIn);
        int panelLeft = centreX - fadeWidth / 2;
        UIRenderHelper.drawStretched(graphics, panelLeft, panelTop + 1, fadeWidth, panelHeight - 2, 0, AllGuiTextures.VALUE_SETTINGS_OUTER_BG);
        if (fadeWidth > 2) {
            UIRenderHelper.drawStretched(graphics, panelLeft + 1, panelTop, fadeWidth - 2, 1, 0, AllGuiTextures.VALUE_SETTINGS_OUTER_BG);
            UIRenderHelper.drawStretched(graphics, panelLeft + 1, panelTop + panelHeight - 1, fadeWidth - 2, 1, 0, AllGuiTextures.VALUE_SETTINGS_OUTER_BG);
        }
        if (fadeWidth >= font.width(title)) {
            graphics.drawString(font, title, centreX - font.width(title) / 2, panelTop + 4, TITLE_COLOR, false);
        }

        PoseStack ps = graphics.pose();
        ps.pushPose();
        ps.translate(centreX, centreY, 0.0F);
        ps.mulPose(Axis.ZP.rotationDegrees(90.0F));
        ps.translate(-BAR_LENGTH / 2.0F, -5.0F, 0.0F);
        renderStrip(graphics);
        ps.popPose();

        int cursorY = Math.round(centreY + BAR_LENGTH / 2.0F - position(this.setting)) - 7;
        String text = BntSuspensionControllerBlockEntity.formatOffset(this.setting);
        int cursorWidth = font.width(text) / 2 * 2 + 3;
        int cursorX = centreX - cursorWidth / 2;
        ps.pushPose();
        ps.translate(0.0F, 0.0F, 4.0F);
        AllGuiTextures.VALUE_SETTINGS_CURSOR_LEFT.render(graphics, cursorX - 3, cursorY);
        UIRenderHelper.drawCropped(graphics, cursorX, cursorY, cursorWidth, 14, 0, AllGuiTextures.VALUE_SETTINGS_CURSOR);
        AllGuiTextures.VALUE_SETTINGS_CURSOR_RIGHT.render(graphics, cursorX + cursorWidth, cursorY);
        graphics.drawString(font, text, cursorX + 2, cursorY + 3, CURSOR_TEXT_COLOR, false);
        ps.popPose();
    }

    private static void renderStrip(GuiGraphics graphics) {
        renderBrassFrame(graphics, -4, -3, BAR_LENGTH + 8, 16);
        UIRenderHelper.drawStretched(graphics, -1, 0, BAR_LENGTH + 2, 10, 0, AllGuiTextures.VALUE_SETTINGS_BAR_BG);
        int step = AllGuiTextures.VALUE_SETTINGS_BAR.getWidth() - 1;
        for (int offset = 0; offset < BAR_LENGTH; offset += step) {
            UIRenderHelper.drawCropped(graphics, offset, 1, Math.min(step, BAR_LENGTH - offset), 8, 0, AllGuiTextures.VALUE_SETTINGS_BAR);
        }
        int milestoneX = 0;
        for (int milestone = 0; milestone <= MAX / MILESTONE_INTERVAL; milestone++) {
            AllGuiTextures.VALUE_SETTINGS_MILESTONE.render(graphics, milestoneX, 1);
            milestoneX += MILESTONE_SIZE + MILESTONE_INTERVAL * STEP;
        }
    }

    private static void renderBrassFrame(GuiGraphics graphics, int x, int y, int w, int h) {
        AllGuiTextures.BRASS_FRAME_TL.render(graphics, x, y);
        AllGuiTextures.BRASS_FRAME_TR.render(graphics, x + w - 4, y);
        AllGuiTextures.BRASS_FRAME_BL.render(graphics, x, y + h - 4);
        AllGuiTextures.BRASS_FRAME_BR.render(graphics, x + w - 4, y + h - 4);
        UIRenderHelper.drawStretched(graphics, x, y + 4, 3, h - 8, 0, AllGuiTextures.BRASS_FRAME_LEFT);
        UIRenderHelper.drawStretched(graphics, x + w - 3, y + 4, 3, h - 8, 0, AllGuiTextures.BRASS_FRAME_RIGHT);
        UIRenderHelper.drawCropped(graphics, x + 4, y, w - 8, 3, 0, AllGuiTextures.BRASS_FRAME_TOP);
        UIRenderHelper.drawCropped(graphics, x + 4, y + h - 3, w - 8, 3, 0, AllGuiTextures.BRASS_FRAME_BOTTOM);
    }

    private static float position(int column) {
        float at = (Math.max(1, column) - 1) / MILESTONE_INTERVAL * MILESTONE_SIZE + column * STEP + 1.5F;
        if (column % MILESTONE_INTERVAL == 0) {
            at += MILESTONE_SIZE / 2.0F;
        }
        if (column > 0) {
            at += MILESTONE_SIZE;
        }
        return at;
    }

    private static class Slot extends ValueBoxTransform {
        private final BntSuspensionControllerBlockEntity be;
        private final Channel channel;

        Slot(BntSuspensionControllerBlockEntity be, Channel channel) {
            this.be = be;
            this.channel = channel;
        }

        private static float angle(BlockState state) {
            return AngleHelper.horizontalAngle(state.getValue(BntSuspensionControllerBlock.FACING)) + 180.0F;
        }

        @Override
        public Vec3 getLocalOffset(LevelAccessor level, BlockPos pos, BlockState state) {
            if (!state.hasProperty(BntSuspensionControllerBlock.FACING)) {
                return null;
            }
            double height = 8.0 + this.be.shownValue(this.channel, AnimationTickHolder.getPartialTicks()) * BntSuspensionControllerBlockEntity.SLIDER_TRAVEL_PX;
            Vec3 local = VecHelper.voxelSpace(8.0 + this.channel.sliderOffset, height, 0.5);
            return VecHelper.rotateCentered(local, angle(state), Direction.Axis.Y);
        }

        @Override
        public void rotate(LevelAccessor level, BlockPos pos, BlockState state, PoseStack ms) {
            TransformStack.of(ms).rotateYDegrees(angle(state));
        }

        @Override
        public float getScale() {
            return 0.25F;
        }
    }
}
