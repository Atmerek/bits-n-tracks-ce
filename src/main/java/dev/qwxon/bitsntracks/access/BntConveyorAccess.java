package dev.qwxon.bitsntracks.access;

import dev.qwxon.bitsntracks.content.conveyor.BntLiftState;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

public interface BntConveyorAccess {
    boolean bnt$isIndustrial();

    void bnt$setIndustrial(boolean industrial);

    boolean bnt$hasCleats();

    void bnt$setCleats(boolean cleats);

    int bnt$cleatTotal();

    void bnt$setCleatTotal(int total);

    boolean bnt$lifts();

    void bnt$setLifts(boolean lifts);

    BntLiftState bnt$lift();

    @Nullable
    IItemHandler bnt$itemHandler();
}
