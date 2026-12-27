package dev.qwxon.bitsntracks.access;

import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import java.util.List;

public interface BntBeltInventoryAccess {
    boolean bnt$applyPending();

    List<TransportedItemStack> bnt$pending();

    boolean bnt$isTaken(TransportedItemStack stack);

    boolean bnt$orderBy(boolean positive);

    void bnt$turnOver(int length);

    void bnt$setLeaving(TransportedItemStack stack);

    void bnt$ageLeaving();
}
