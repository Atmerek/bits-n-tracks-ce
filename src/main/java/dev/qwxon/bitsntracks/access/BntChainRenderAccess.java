package dev.qwxon.bitsntracks.access;

public interface BntChainRenderAccess {
    int bnt$renderDecision();

    void bnt$setRenderDecision(int decision);

    boolean bnt$queueRenderRefresh();

    void bnt$renderRefreshDone();
}
