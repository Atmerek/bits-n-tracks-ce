package dev.qwxon.bitsntracks.access;

public interface BntChainRenderAccess {
    int bnt$renderDecision();

    void bnt$setRenderDecision(int decision);

    long bnt$decisionTick();

    void bnt$setDecisionTick(long tick);

    boolean bnt$queueRenderRefresh();

    void bnt$renderRefreshDone();
}
