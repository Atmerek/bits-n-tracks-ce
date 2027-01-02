package dev.qwxon.bitsntracks.interaction;

import dev.qwxon.bitsntracks.compat.BntToolgun;
import dev.qwxon.bitsntracks.content.kinetics.cogwheel_chain.BntTrackPaint;
import dev.qwxon.bitsntracks.content.suspension.BntSuspensionControllerBlockEntity;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class BntNetwork {
    private static final String VERSION = "9";

    private BntNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(VERSION);
        registrar.playToServer(
            BntRouteSidePayload.TYPE,
            BntRouteSidePayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> BntCogwheelInteraction.routeFromClient(context.player(), payload)));

        registrar.playToServer(
            BntBeltTensionPayload.TYPE,
            BntBeltTensionPayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> BntBeltTensionHandler.applyFromClient(context.player(), payload)));

        registrar.playToServer(
            BntGrouserPayload.TYPE,
            BntGrouserPayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> BntGrouserHandler.applyFromClient(context.player(), payload)));

        registrar.playToServer(
            BntTrackPaintPayload.TYPE,
            BntTrackPaintPayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> BntTrackPaint.applyFromClient(context.player(), payload)));

        registrar.playToServer(
            BntTirePayload.TYPE,
            BntTirePayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> BntTireHandler.wrapFromClient(context.player(), payload)));

        registrar.playToServer(
            BntTuningModePayload.TYPE,
            BntTuningModePayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> BntTuningHandler.modeFromClient(context.player(), payload)));

        registrar.playToServer(
            BntAlignmentModePayload.TYPE,
            BntAlignmentModePayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> BntCogwheelInteraction.alignmentModeFromClient(context.player(), payload)));

        registrar.playToServer(
            BntSuspensionPayload.TYPE,
            BntSuspensionPayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> BntSuspensionHandler.placeFromClient(context.player(), payload)));

        registrar.playToServer(
            BntTuningPayload.TYPE,
            BntTuningPayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> BntTuningHandler.tuneFromClient(context.player(), payload)));

        registrar.playToServer(
            BntLeverPayload.TYPE,
            BntLeverPayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> BntLeverHandler.applyFromClient(context.player(), payload)));

        registrar.playToServer(
            BntControllerSliderPayload.TYPE,
            BntControllerSliderPayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> BntSuspensionControllerBlockEntity.sliderFromClient((ServerPlayer)context.player(), payload)));

        registrar.playToClient(
            BntToolMessagePayload.TYPE,
            BntToolMessagePayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> BntToolMessages.receive(payload.message())));

        registrar.optional().playToClient(
            BntPassablePayload.TYPE,
            BntPassablePayload.CODEC,
            (payload, context) -> context.enqueueWork(() -> BntToolgun.receive(payload.subLevels())));
    }
}
